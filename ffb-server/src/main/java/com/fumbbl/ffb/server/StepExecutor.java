package com.fumbbl.ffb.server;

import com.fumbbl.ffb.server.GameState.StepExecutionMode;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepException;
import com.fumbbl.ffb.server.step.StepResult;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.util.StringTool;

import java.util.ArrayList;
import java.util.List;

class StepExecutor {

	private enum Transition {
		WAIT_FOR_COMMAND,
		START,
		FORWARD_COMMAND
	}

	private static class Context {
		StepExecutionMode mode;
		ReceivedCommand receivedCommand;
		StepAction action;
		Transition transition;
		boolean shouldContinue = true;

		Context(StepExecutionMode mode, ReceivedCommand receivedCommand) {
			this.mode = mode;
			this.receivedCommand = receivedCommand;
		}
	}

	private final GameState gameState;
	private IStep fCurrentStep;

	StepExecutor(GameState gameState) {
		this.gameState = gameState;
	}

	IStep getCurrentStep() {
		return fCurrentStep;
	}

	void setCurrentStep(IStep step) {
		fCurrentStep = step;
	}

	void pushCurrentStepOnStack() {
		if (fCurrentStep != null) {
			gameState.getStepStack().push(fCurrentStep);
		}
	}

	void cleanupStepStack(String pGotoLabel) {
		if (!StringTool.isProvided(pGotoLabel)) {
			return;
		}

		List<IStep> poppedSteps = new ArrayList<>();
		while (gameState.getStepStack().peek() != null) {
			if (pGotoLabel.equals(gameState.getStepStack().peek().getLabel())) {
				return;
			} else {
				poppedSteps.add(gameState.getStepStack().pop());
			}
		}

		gameState.getStepStack().push(poppedSteps);
	}

	void startNextStep() {
		if (progressToNextStep()) {
			logCurrentStep();
			execute(StepExecutionMode.Start, null);
		}
	}

	/**
	 * Continues a restored step stack whose current step had already finished when the game state was persisted
	 * (e.g. a checkpoint). Without this nothing would trigger the next step and the game would be stuck.
	 *
	 * @return true if execution was continued
	 */
	boolean resumeFinishedStep() {
		if ((fCurrentStep == null) || (fCurrentStep.getResult() == null)
			|| (fCurrentStep.getResult().getNextAction() != StepAction.NEXT_STEP)) {
			return false;
		}
		startNextStep();
		return true;
	}

	void handleCommand(ReceivedCommand receivedCommand) {
		if (fCurrentStep == null) {
			startNextStep();
		}
		if (fCurrentStep != null) {
			execute(StepExecutionMode.HandleCommand, receivedCommand);
		}
	}

	void execute(StepExecutionMode mode, ReceivedCommand receivedCommand) {
		Context ctx = new Context(mode, receivedCommand);
		 do {
			executeCurrentStep(ctx);
			processFlowControl(ctx);
			processStepResult(ctx);
			applyTransition(ctx);
		} while (ctx.shouldContinue);
	}

	private boolean progressToNextStep() {
		fCurrentStep = gameState.getStepStack().pop();
		return fCurrentStep != null;
	}

	private void logCurrentStep() {
		gameState.getServer().getDebugLog().logCurrentStep(IServerLogLevel.DEBUG, gameState);
	}

	private void executeCurrentStep(Context ctx) {
		if (ctx.mode == StepExecutionMode.Start) {
			fCurrentStep.start();
		} else if (ctx.receivedCommand != null) {
			fCurrentStep.handleCommand(ctx.receivedCommand);
		}

		while (fCurrentStep.getResult().getNextAction().triggerRepeat()) {
			fCurrentStep.repeat();
		}

		UtilServerGame.syncGameModel(fCurrentStep);

		ctx.action = fCurrentStep.getResult().getNextAction();

		persistCheckpoint(ctx.action);
	}

	/**
	 * Persists the game state if the current step marked itself as a recovery point. This happens after the step result
	 * has been synchronized, so the snapshot's game log contains it, and before the next step is started, so the
	 * snapshot's current step is the finished step (see {@link #resumeFinishedStep()}).
	 */
	private void persistCheckpoint(StepAction action) {
		StepResult result = fCurrentStep.getResult();
		if (!result.isCheckpoint()) {
			return;
		}
		result.setCheckpoint(false);
		if (action == StepAction.NEXT_STEP) {
			gameState.getServer().getGameCache().queueDbUpdate(gameState, true);
		}
	}

	private void processFlowControl(Context ctx) {
		if (ctx.action.triggerGoto()) {
			handleStepResultGotoLabel(fCurrentStep.getResult().getNextActionParameter());
		}
	}

	private void handleStepResultGotoLabel(String pGotoLabel) {
		if (!StringTool.isProvided(pGotoLabel)) {
			String stepName = (fCurrentStep != null) ? fCurrentStep.getId().getName() : "unknown";
			throw new StepException("Step " + stepName + ": No goto label set.");
		}
		fCurrentStep = null;
		while (gameState.getStepStack().peek() != null) {
			if (pGotoLabel.equals(gameState.getStepStack().peek().getLabel())) {
				return;
			} else {
				gameState.getStepStack().pop();
			}
		}
		throw new StepException("Goto unknown label " + pGotoLabel);
	}

	private void processStepResult(Context ctx) {
		if (!ctx.action.triggerNextStep()) {
			ctx.transition = Transition.WAIT_FOR_COMMAND;
		} else if (ctx.action.forwardCommand()) {
			ctx.transition = Transition.FORWARD_COMMAND;
		} else {
			ctx.transition = Transition.START;
		}
	}

	private void applyTransition(Context ctx) {
		switch (ctx.transition) {
			case WAIT_FOR_COMMAND:
				ctx.shouldContinue = false;
				break;
			case FORWARD_COMMAND:
				progressToNextStep();
				ctx.mode = StepExecutionMode.HandleCommand;
				break;
			case START:
				if (progressToNextStep()) {
					logCurrentStep();
					ctx.mode = StepExecutionMode.Start;
					ctx.receivedCommand = null;
				} else {
					ctx.shouldContinue = false;
				}
				break;
			default:
				ctx.shouldContinue = false;
				break;
		}
	}
}
