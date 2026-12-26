package com.fumbbl.ffb.server.step.bb2025;

import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.TargetSelectionState;
import com.fumbbl.ffb.net.commands.ClientCommandBlock;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.step.bb2025.block.StepInitBlocking;
import com.fumbbl.ffb.server.step.bb2025.move.StepInitMoving;
import com.fumbbl.ffb.server.step.bb2025.shared.StepInitSelecting;
import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Block commands sent while a blitz target is declared.
 */
class BlitzTargetValidationTest {
	private static final String ATTACKER = "attacker";
	private static final String TARGET = "target";
	private static final String OTHER = "other";
	private static final String END_LABEL = "end";

	private GameState gameState;
	private Game game;
	private FieldModel fieldModel;
	private ActingPlayer actingPlayer;
	private MockedStatic<UtilServerSteps> utilServerSteps;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		game = mock(Game.class);
		fieldModel = mock(FieldModel.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(gameState.getStepStack()).thenReturn(mock(StepStack.class));
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
		addPlayer(ATTACKER);
		addPlayer(TARGET);
		addPlayer(OTHER);

		actingPlayer = new ActingPlayer(game);
		actingPlayer.setPlayerId(ATTACKER);
		actingPlayer.setPlayerAction(PlayerAction.BLITZ_MOVE);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(fieldModel.getTargetSelectionState()).thenReturn(new TargetSelectionState(TARGET).select());

		utilServerSteps = mockStatic(UtilServerSteps.class);
		utilServerSteps.when(() -> UtilServerSteps.checkCommandIsFromCurrentPlayer(any(), any())).thenReturn(true);
		utilServerSteps.when(() -> UtilServerSteps.checkCommandWithActingPlayer(any(), any())).thenReturn(true);
	}

	@AfterEach
	void tearDown() {
		utilServerSteps.close();
	}

	@Test
	void blockBeforeMovingIsOnlyAcceptedAgainstTarget() {
		assertEquals(StepAction.CONTINUE, block(new StepInitSelecting(gameState), OTHER));
		assertEquals(StepAction.GOTO_LABEL, block(new StepInitSelecting(gameState), TARGET));
	}

	@Test
	void blockAfterMovingIsOnlyAcceptedAgainstTarget() {
		assertEquals(StepAction.CONTINUE, block(new StepInitMoving(gameState), OTHER));
		assertEquals(StepAction.GOTO_LABEL_AND_REPEAT, block(new StepInitMoving(gameState), TARGET));
	}

	@Test
	void blockSequenceOnlyAcceptsTarget() {
		actingPlayer.setPlayerAction(PlayerAction.BLITZ);

		assertEquals(StepAction.CONTINUE, block(new StepInitBlocking(gameState), OTHER));
		verify(game, never()).setDefenderId(OTHER);
		assertEquals(StepAction.NEXT_STEP, block(new StepInitBlocking(gameState), TARGET));
		verify(game).setDefenderId(TARGET);
	}

	@Test
	void maximumCarnageIsAcceptedAgainstOtherOpponent() {
		actingPlayer.setPlayerAction(PlayerAction.MAXIMUM_CARNAGE);

		assertEquals(StepAction.NEXT_STEP, block(new StepInitBlocking(gameState), OTHER));
	}

	@Test
	void blockKindSelectionIsAcceptedForPlayerHitByBallAndChain() {
		StepInitBlocking step = new StepInitBlocking(gameState);

		assertEquals(StepAction.NEXT_STEP, block(step, OTHER,
			new StepParameter(StepParameterKey.BLOCK_DEFENDER_ID, OTHER)));
	}

	@Test
	void blockWithoutDeclaredTargetIsAcceptedAgainstAnyOpponent() {
		actingPlayer.setPlayerAction(PlayerAction.BLOCK);
		when(fieldModel.getTargetSelectionState()).thenReturn(null);

		assertEquals(StepAction.GOTO_LABEL, block(new StepInitSelecting(gameState), OTHER));
		assertEquals(StepAction.NEXT_STEP, block(new StepInitBlocking(gameState), OTHER));
	}

	private StepAction block(AbstractStep step, String defenderId, StepParameter... parameters) {
		StepParameterSet parameterSet = new StepParameterSet();
		parameterSet.add(new StepParameter(StepParameterKey.GOTO_LABEL_ON_END, END_LABEL));
		for (StepParameter parameter : parameters) {
			parameterSet.add(parameter);
		}
		step.init(parameterSet);
		step.handleCommand(new ReceivedCommand(
			new ClientCommandBlock(ATTACKER, defenderId, false, false, false, false, false), mock(Session.class)));
		return step.getResult().getNextAction();
	}

	private void addPlayer(String id) {
		Player<?> player = mock(Player.class);
		when(player.getId()).thenReturn(id);
		when(game.getPlayerById(id)).thenAnswer(invocation -> player);
		when(fieldModel.getPlayerState(player)).thenReturn(new PlayerState(PlayerState.STANDING).changeActive(true));
	}
}
