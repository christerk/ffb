package com.fumbbl.ffb.test.skill.block;

import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.model.BlockKind;
import com.fumbbl.ffb.model.BlockTarget;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandBlockOrReRollChoiceForTarget;
import com.fumbbl.ffb.net.commands.ClientCommandSynchronousMultiBlock;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.net.commands.ServerCommandModelSync;
import com.fumbbl.ffb.report.mixed.ReportInjury;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.test.Commands;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.StepEngine;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MultipleBlockBothDownTest {

	private TestServer testServer;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
	}

	@Test
	public void bothDefendersAndTheAttackerAreDroppedOnBothDown() {
		GameState state = setUpMultipleBlock();
		// three dice per target, the defender chooses; every armour roll holds
		TestRolls.on(state).block("bothdown", "bothdown", "bothdown", "bothdown", "bothdown", "bothdown")
			.armor(1, 1).armor(1, 1).armor(1, 1).armor(1, 1);

		bothDownOnBothTargets(state);

		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase(), "away1");
		assertEquals(PlayerState.PRONE, playerState(state, "away2").getBase(), "away2");
		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase(), "home1");
	}

	@Test
	public void injuryOfTheDefenderIsAppliedOnBothDown() {
		GameState state = setUpMultipleBlock();
		// the armour of the first defender breaks, they are knocked out
		TestRolls.on(state).block("bothdown", "bothdown", "bothdown", "bothdown", "bothdown", "bothdown")
			.armor(6, 6).injury(4, 4).armor(1, 1).armor(1, 1).armor(1, 1);

		bothDownOnBothTargets(state);

		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase(), "away1");
		assertEquals(PlayerState.PRONE, playerState(state, "away2").getBase(), "away2");
		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase(), "home1");
	}

	@Test
	public void injuryOfDefenderKnockedOutByTheirSaboteurIsHandledOnce() {
		GameState state = setUpMultipleBlock("Saboteur");
		// the sabotage succeeds, afterwards every armour roll holds
		TestRolls.on(state).block("bothdown", "bothdown", "bothdown", "bothdown", "bothdown", "bothdown")
			.general(4).armor(1, 1).armor(1, 1).armor(1, 1);

		bothDownOnBothTargets(state);
		Skill saboteur = state.getGame().getPlayerById("away1")
			.getSkillWithProperty(NamedProperties.canSabotageBlockerOnKnockdown);
		StepEngine.respond(state, new ClientCommandUseSkill(saboteur, true, "away1", null, false));

		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase(), "away1");
		assertEquals(PlayerState.PRONE, playerState(state, "away2").getBase(), "away2");
		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase(), "home1");
		assertEquals(injuryReports(state, "away2"), injuryReports(state, "away1"));
	}

	private long injuryReports(GameState state, String playerId) {
		return Arrays.stream(state.getGameLog().getServerCommands())
			.filter(command -> command instanceof ServerCommandModelSync)
			.flatMap(command -> Arrays.stream(((ServerCommandModelSync) command).getReportList().getReports()))
			.filter(report -> report instanceof ReportInjury && playerId.equals(((ReportInjury) report).getDefenderId()))
			.count();
	}

	private void bothDownOnBothTargets(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.BLOCK));
		StepEngine.respond(state, new ClientCommandSynchronousMultiBlock(Arrays.asList(
			new BlockTarget("away1", BlockKind.BLOCK, playerState(state, "away1")),
			new BlockTarget("away2", BlockKind.BLOCK, playerState(state, "away2")))));
		StepEngine.respond(state, new ClientCommandBlockOrReRollChoiceForTarget("away1", 0, -1, null));
		StepEngine.respond(state, new ClientCommandBlockOrReRollChoiceForTarget("away2", 0, -1, null));
	}

	private GameState setUpMultipleBlock(String... firstDefenderSkills) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player("home1", player -> player.at(7, 7).stats(6, 3, 3, 5, 8).skill("Multiple Block")))
			.withTeam(false, team -> team
				.player("away1", player -> {
					player.at(8, 7).stats(6, 3, 3, 5, 9);
					Arrays.stream(firstDefenderSkills).forEach(player::skill);
				})
				.player("away2", player -> player.at(8, 8).stats(6, 3, 3, 5, 9)))
			.build();
	}

	private PlayerState playerState(GameState state, String playerId) {
		Game game = state.getGame();
		return game.getFieldModel().getPlayerState(game.getPlayerById(playerId));
	}
}
