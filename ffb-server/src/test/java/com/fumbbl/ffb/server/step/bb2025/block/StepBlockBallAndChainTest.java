package com.fumbbl.ffb.server.step.bb2025.block;

import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.action.block.UtilBlockSequence;
import com.fumbbl.ffb.util.UtilCards;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepBlockBallAndChainTest {
	private static final String LABEL = "pushback";
	private static final PlayerState STANDING = new PlayerState(PlayerState.STANDING).changeActive(true);
	private static final PlayerState PRONE = new PlayerState(PlayerState.PRONE);

	private FieldModel fieldModel;
	private ActingPlayer actingPlayer;
	private Player<?> attacker;
	private Player<?> defender;

	private MockedStatic<UtilCards> utilCards;
	private MockedStatic<UtilBlockSequence> utilBlockSequence;

	private StepBlockBallAndChain step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		fieldModel = mock(FieldModel.class);
		actingPlayer = mock(ActingPlayer.class);
		attacker = mock(Player.class);
		defender = mock(Player.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(mock(StepStack.class));
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		doReturn(defender).when(game).getDefender();
		doReturn(attacker).when(actingPlayer).getPlayer();
		when(fieldModel.getPlayerState(attacker)).thenReturn(new PlayerState(PlayerState.MOVING));

		utilCards = mockStatic(UtilCards.class);
		utilCards.when(() -> UtilCards.hasSkillWithProperty(attacker, NamedProperties.movesRandomly)).thenReturn(true);
		utilBlockSequence = mockStatic(UtilBlockSequence.class);
		utilBlockSequence.when(() -> UtilBlockSequence.initPushback(any())).thenReturn(new StepParameterSet());

		step = new StepBlockBallAndChain(gameState);
		StepParameterSet parameterSet = new StepParameterSet();
		parameterSet.add(new StepParameter(StepParameterKey.GOTO_LABEL_ON_PUSHBACK, LABEL));
		step.init(parameterSet);
	}

	@AfterEach
	void tearDown() {
		utilCards.close();
		utilBlockSequence.close();
	}

	@Test
	void failedRushIntoStandingPlayerProceedsToBlockRoll() {
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING));
		step.setParameter(new StepParameter(StepParameterKey.END_TURN, true));

		step.start();

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		verify(fieldModel, never()).setPlayerState(eq(attacker), any());
		verify(actingPlayer, never()).setFellFromRush(anyBoolean());
	}

	@Test
	void failedRushIntoPronePlayerPushesBack() {
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, PRONE));
		step.setParameter(new StepParameter(StepParameterKey.END_TURN, true));

		step.start();

		assertEquals(StepAction.GOTO_LABEL, step.getResult().getNextAction());
		verify(fieldModel).setPlayerState(defender, PRONE.changeBase(PlayerState.HIT_ON_GROUND));
		verify(actingPlayer, never()).setFellFromRush(anyBoolean());
	}

	@Test
	void avoidedFallClearsFailedRush() {
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING));
		step.setParameter(new StepParameter(StepParameterKey.END_TURN, true));
		step.setParameter(new StepParameter(StepParameterKey.END_TURN, false));

		step.start();

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		verify(actingPlayer).setFellFromRush(false);
	}
}
