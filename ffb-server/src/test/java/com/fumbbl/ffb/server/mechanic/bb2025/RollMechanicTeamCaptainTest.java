package com.fumbbl.ffb.server.mechanic.bb2025;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.LeaderState;
import com.fumbbl.ffb.ReRollSources;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.TurnData;
import com.fumbbl.ffb.report.ReportId;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Team Captain must not save used re-rolls, even if all dice show a 6.
 */
class RollMechanicTeamCaptainTest {

	private final RollMechanic mechanic = new RollMechanic();
	private final IStep step = mock(IStep.class);
	private final StepResult stepResult = new StepResult();
	private final DiceRoller diceRoller = mock(DiceRoller.class);
	private final Player<?> player = mock(Player.class);
	private TurnData turnData;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		FieldModel fieldModel = mock(FieldModel.class);
		Team team = mock(Team.class);
		Team opposingTeam = mock(Team.class);
		Player<?> captain = mock(Player.class);
		turnData = new TurnData(game, true);

		when(step.getGameState()).thenReturn(gameState);
		when(step.getResult()).thenReturn(stepResult);
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getDiceRoller()).thenReturn(diceRoller);
		when(diceRoller.rollDice(anyInt())).thenReturn(6);
		when(game.isHomePlaying()).thenReturn(true);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getTeamHome()).thenReturn(team);
		when(game.getTeamAway()).thenReturn(opposingTeam);
		when(game.getTurnDataHome()).thenReturn(turnData);
		when(team.getId()).thenReturn("teamId");
		when(team.hasPlayer(player)).thenReturn(true);
		when(team.getPlayers()).thenReturn(new Player<?>[]{player, captain});
		when(player.getId()).thenReturn("playerId");
		when(captain.hasSkillProperty(any())).thenReturn(true);
		when(fieldModel.getPlayerCoordinate(any())).thenReturn(new FieldCoordinate(5, 5));
	}

	@Test
	void teamReRollIsAlwaysConsumed() {
		turnData.setReRolls(2);

		assertTrue(mechanic.useReRoll(step, ReRollSources.TEAM_RE_ROLL, player));

		assertEquals(1, turnData.getReRolls());
		verify(diceRoller, never()).rollDice(anyInt());
		assertNoTeamCaptainReport();
	}

	@Test
	void leaderReRollIsAlwaysConsumed() {
		turnData.setReRolls(1);
		turnData.setLeaderState(LeaderState.AVAILABLE);

		assertTrue(mechanic.useReRoll(step, ReRollSources.TEAM_RE_ROLL, player));

		assertEquals(0, turnData.getReRolls());
		assertEquals(LeaderState.USED, turnData.getLeaderState());
		assertNoTeamCaptainReport();
	}

	@Test
	void mascotIsAlwaysConsumed() {
		InducementType mascotType = mock(InducementType.class);
		when(mascotType.hasUsage(Usage.CONDITIONAL_REROLL)).thenReturn(true);
		turnData.getInducementSet().addInducement(new Inducement(mascotType, 1));

		assertTrue(mechanic.useReRoll(step, ReRollSources.MASCOT, player));

		assertEquals(0, turnData.getInducementSet().get(mascotType).getUsesLeft());
		verify(diceRoller, times(1)).rollDice(anyInt());
		assertNoTeamCaptainReport();
	}

	private void assertNoTeamCaptainReport() {
		assertTrue(Arrays.stream(stepResult.getReportList().getReports())
			.noneMatch(report -> report.getId() == ReportId.TEAM_CAPTAIN_ROLL));
	}
}
