package com.fumbbl.ffb.server;

import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepResult;
import com.fumbbl.ffb.server.step.StepStack;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepExecutorTest {

	private GameState gameState;
	private StepStack stepStack;
	private StepExecutor executor;
	private GameCache gameCache;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		gameCache = mock(GameCache.class);
		when(server.getGameCache()).thenReturn(gameCache);
		stepStack = new StepStack(gameState);
		when(gameState.getStepStack()).thenReturn(stepStack);
		executor = new StepExecutor(gameState);
	}

	@Test
	void resumeFinishedStepStartsNextStepWhenRestoredStepHadFinished() {
		IStep checkpoint = step(StepAction.NEXT_STEP);
		IStep next = step(StepAction.CONTINUE);
		stepStack.push(next);
		executor.setCurrentStep(checkpoint);

		assertTrue(executor.resumeFinishedStep());

		verify(next).start();
		assertSame(next, executor.getCurrentStep());
		assertNull(stepStack.peek());
	}

	@Test
	void resumeFinishedStepKeepsWaitingStep() {
		IStep waiting = step(StepAction.CONTINUE);
		IStep next = step(StepAction.CONTINUE);
		stepStack.push(next);
		executor.setCurrentStep(waiting);

		assertFalse(executor.resumeFinishedStep());

		verify(next, never()).start();
		assertSame(waiting, executor.getCurrentStep());
		assertSame(next, stepStack.peek());
	}

	@Test
	void resumeFinishedStepDoesNothingWithoutCurrentStep() {
		IStep next = step(StepAction.CONTINUE);
		stepStack.push(next);

		assertFalse(executor.resumeFinishedStep());

		verify(next, never()).start();
		assertSame(next, stepStack.peek());
	}

	@Test
	void checkpointIsPersistedWhileFinishedStepIsStillCurrent() {
		IStep checkpoint = step(StepAction.NEXT_STEP);
		checkpoint.getResult().setCheckpoint(true);
		IStep next = step(StepAction.CONTINUE);
		stepStack.push(next);
		stepStack.push(checkpoint);
		IStep[] currentWhenPersisted = new IStep[1];
		doAnswer(invocation -> {
			currentWhenPersisted[0] = executor.getCurrentStep();
			return null;
		}).when(gameCache).queueDbUpdate(gameState, true);

		executor.startNextStep();

		verify(gameCache).queueDbUpdate(gameState, true);
		assertSame(checkpoint, currentWhenPersisted[0]);
		assertFalse(checkpoint.getResult().isCheckpoint());
		assertSame(next, executor.getCurrentStep());
	}

	@Test
	void checkpointIsIgnoredIfStepDidNotFinish() {
		IStep waiting = step(StepAction.CONTINUE);
		waiting.getResult().setCheckpoint(true);
		stepStack.push(waiting);

		executor.startNextStep();

		verify(gameCache, never()).queueDbUpdate(any(), anyBoolean());
		assertFalse(waiting.getResult().isCheckpoint());
	}

	@Test
	void stepsWithoutCheckpointAreNotPersisted() {
		stepStack.push(step(StepAction.CONTINUE));
		stepStack.push(step(StepAction.NEXT_STEP));

		executor.startNextStep();

		verify(gameCache, never()).queueDbUpdate(any(), anyBoolean());
	}

	private IStep step(StepAction nextAction) {
		IStep step = mock(IStep.class);
		StepResult result = new StepResult();
		result.setNextAction(nextAction);
		result.setSynchronize(false);
		when(step.getResult()).thenReturn(result);
		return step;
	}
}
