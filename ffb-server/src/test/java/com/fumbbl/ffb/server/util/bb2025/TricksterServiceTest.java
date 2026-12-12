package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepFactory;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.bb2025.block.TricksterTrigger;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TricksterServiceTest {

	private final TricksterService service = new TricksterService();
	private GameState gameState;
	private StepFactory stepFactory;
	private StepStack stepStack;
	private IStep tricksterStep;
	private MockedStatic<UtilServerDialog> dialogMock;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		stepFactory = mock(StepFactory.class);
		stepStack = mock(StepStack.class);
		tricksterStep = mock(IStep.class);
		when(gameState.getStepFactory()).thenReturn(stepFactory);
		when(gameState.getStepStack()).thenReturn(stepStack);
		when(stepFactory.create(eq(StepId.TRICKSTER), isNull(), any())).thenReturn(tricksterStep);
		dialogMock = mockStatic(UtilServerDialog.class);
	}

	@AfterEach
	void tearDown() {
		dialogMock.close();
	}

	@Test
	void pushesTricksterStepAboveCurrentStepForTargetWithTrickster() {
		Player<?> target = mock(Player.class);
		when(target.getId()).thenReturn("target");
		when(target.hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)).thenReturn(true);

		assertTrue(service.pushTricksterForStarPlayerRule(gameState, target));

		InOrder order = inOrder(gameState, stepStack);
		order.verify(gameState).pushCurrentStepOnStack();
		order.verify(stepStack).push(Collections.singletonList(tricksterStep));
		dialogMock.verify(() -> UtilServerDialog.hideDialog(gameState));

		ArgumentCaptor<StepParameterSet> parameters = ArgumentCaptor.forClass(StepParameterSet.class);
		verify(stepFactory).create(eq(StepId.TRICKSTER), isNull(), parameters.capture());
		assertEquals(TricksterTrigger.STAR_PLAYER_RULE, parameters.getValue().get(StepParameterKey.TRICKSTER_TRIGGER).getValue());
		assertEquals("target", parameters.getValue().get(StepParameterKey.TARGET_PLAYER_ID).getValue());
	}

	@Test
	void doesNothingForTargetWithoutTrickster() {
		Player<?> target = mock(Player.class);
		when(target.hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)).thenReturn(false);

		assertFalse(service.pushTricksterForStarPlayerRule(gameState, target));

		verify(gameState, never()).pushCurrentStepOnStack();
		verify(stepStack, never()).push(anyList());
		verifyNoInteractions(stepFactory);
		dialogMock.verifyNoInteractions();
	}

	@Test
	void doesNothingWithoutTarget() {
		assertFalse(service.pushTricksterForStarPlayerRule(gameState, null));

		verify(gameState, never()).pushCurrentStepOnStack();
		verifyNoInteractions(stepFactory);
	}
}
