package com.fumbbl.ffb.server.step.bb2025.shared;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeBlock;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeDropGFI;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.util.UtilServerInjury;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepDropFallingPlayersTest {
	private static final PlayerState MOVING = new PlayerState(PlayerState.MOVING).changeActive(true);
	private static final PlayerState FALLING = MOVING.changeBase(PlayerState.FALLING);

	private final List<InjuryTypeServer<?>> attackerInjuries = new ArrayList<>();

	private FieldModel fieldModel;
	private ActingPlayer actingPlayer;
	private Player<?> attacker;

	private MockedStatic<UtilServerInjury> utilServerInjury;

	private StepDropFallingPlayers step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		fieldModel = mock(FieldModel.class);
		actingPlayer = mock(ActingPlayer.class);
		attacker = mock(Player.class);
		Player<?> defender = mock(Player.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(mock(StepStack.class));
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		doReturn(defender).when(game).getDefender();
		doReturn(attacker).when(actingPlayer).getPlayer();
		when(actingPlayer.getPlayerId()).thenReturn("attacker");
		when(attacker.getId()).thenReturn("attacker");
		when(fieldModel.getPlayerState(defender)).thenReturn(new PlayerState(PlayerState.BLOCKED));
		when(fieldModel.getPlayerCoordinate(defender)).thenReturn(new FieldCoordinate(11, 7));
		when(fieldModel.getPlayerCoordinate(attacker)).thenReturn(new FieldCoordinate(10, 7));

		utilServerInjury = mockStatic(UtilServerInjury.class);
		utilServerInjury.when(() -> UtilServerInjury.handleInjury(any(), any(), any(), eq(attacker), any(), any(), any(),
			eq(ApothecaryMode.ATTACKER))).thenAnswer(invocation -> {
				attackerInjuries.add(invocation.getArgument(1));
				return mock(InjuryResult.class);
			});

		step = new StepDropFallingPlayers(gameState);
	}

	@AfterEach
	void tearDown() {
		utilServerInjury.close();
	}

	@Test
	void standingAttackerFallsFromFailedRushAfterBlock() {
		givenAttacker(MOVING, true);

		step.start();

		verify(fieldModel).setPlayerState(attacker, FALLING);
		assertEquals(1, attackerInjuries.size());
		assertEquals(InjuryTypeDropGFI.class, attackerInjuries.get(0).getClass());
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	@Test
	void attackerKnockedDownByBlockIsInjuredOnceByTheBlock() {
		givenAttacker(FALLING, true);

		step.start();

		assertEquals(1, attackerInjuries.size());
		assertEquals(InjuryTypeBlock.class, attackerInjuries.get(0).getClass());
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	@Test
	void attackerStaysOnFeetWithoutFailedRush() {
		givenAttacker(MOVING, false);

		step.start();

		verify(fieldModel, never()).setPlayerState(any(), any());
		assertTrue(attackerInjuries.isEmpty());
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	private void givenAttacker(PlayerState playerState, boolean fellFromRush) {
		when(fieldModel.getPlayerState(attacker)).thenReturn(playerState);
		when(actingPlayer.isFellFromRush()).thenReturn(fellFromRush);
	}
}
