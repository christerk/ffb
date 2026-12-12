package com.fumbbl.ffb.test.pass;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.net.commands.ServerCommandModelSync;
import com.fumbbl.ffb.report.IReport;
import com.fumbbl.ffb.report.mixed.ReportPassRoll;
import com.fumbbl.ffb.report.mixed.ReportThrowTeamMateRoll;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.test.Commands;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.StepEngine;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModifiedOnePassTest {

	private static final FieldCoordinate SHORT_PASS_TARGET = new FieldCoordinate(14, 7);

	private TestServer server;

	@BeforeEach
	void setUp() throws Exception {
		server = new TestServer();
	}

	@Test
	void passWithModifiedOneIsInaccurate() {
		GameState state = buildState("Pass");

		// pass roll 2 - 1 (short pass), three scatters, one bounce
		pass(state, PlayerAction.PASS_MOVE, 2, 1, 5, 1, 1);

		assertEquals(PassResult.INACCURATE, singleReport(state, ReportPassRoll.class).getResult());
	}

	@Test
	void bombWithModifiedOneIsInaccurate() {
		GameState state = buildState("Bombardier");

		pass(state, PlayerAction.THROW_BOMB, 2, 1, 5, 1, 1);

		assertEquals(PassResult.INACCURATE, singleReport(state, ReportPassRoll.class).getResult());
	}

	@Test
	void hailMaryPassWithModifiedOneSucceedsAndReportsMatchingMinimumRoll() {
		GameState state = buildState("Hail Mary Pass");

		// pass roll 4 - 3 (long bomb)
		pass(state, PlayerAction.HAIL_MARY_PASS, 4, 1, 5, 1, 1);

		ReportPassRoll report = singleReport(state, ReportPassRoll.class);
		assertEquals(PassResult.INACCURATE, report.getResult());
		assertTrue(report.isSuccessful());
		assertEquals(4, report.getMinimumRoll());
	}

	@Test
	void hailMaryPassWithModifiedZeroIsFumble() {
		GameState state = buildState("Hail Mary Pass");

		pass(state, PlayerAction.HAIL_MARY_PASS, 3, 1);

		assertEquals(PassResult.FUMBLE, singleReport(state, ReportPassRoll.class).getResult());
	}

	@Test
	void throwTeamMateWithModifiedOneIsStillFumble() {
		GameState state = buildState("Throw Team-Mate");
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("thrower", PlayerAction.THROW_TEAM_MATE));
		StepEngine.respond(state, Commands.pickUpTeamMate("thrower", "stunty"));
		TestRolls.on(state).general(2, 6);

		StepEngine.respond(state, Commands.throwTeamMate("thrower", SHORT_PASS_TARGET));

		ReportThrowTeamMateRoll report = singleReport(state, ReportThrowTeamMateRoll.class);
		assertEquals(PassResult.FUMBLE, report.getPassResult());
		assertFalse(report.isSuccessful());
	}

	private GameState buildState(String throwerSkill) {
		return new GameStateBuilder(server.getGameState())
			.withRule("BB2025").withWeather(Weather.NICE).withBallAt(10, 7)
			.withTeam(true, team -> team
				.player("thrower", player -> player.at(10, 7).stats(6, 5, 3, 4, 9).skill(throwerSkill))
				.player("stunty", player -> player.at(10, 8).stats(6, 2, 3, 0, 7).skill("Right Stuff")))
			.withTeam(false, team -> team.player("opponent", player -> player.at(20, 1).stats(6, 3, 3, 5, 8)))
			.build();
	}

	private void pass(GameState state, PlayerAction action, int... rolls) {
		TestRolls.on(state).general(rolls);
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("thrower", action));
		StepEngine.respond(state, Commands.pass("thrower", SHORT_PASS_TARGET));
	}

	private <T extends IReport> T singleReport(GameState state, Class<T> reportClass) {
		List<T> reports = Arrays.stream(state.getGameLog().getServerCommands())
			.filter(command -> command instanceof ServerCommandModelSync)
			.flatMap(command -> Arrays.stream(((ServerCommandModelSync) command).getReportList().getReports()))
			.filter(reportClass::isInstance)
			.map(reportClass::cast)
			.collect(Collectors.toList());
		assertEquals(1, reports.size());
		return reports.get(0);
	}
}
