package com.fumbbl.ffb.test.skill.block;

import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.net.commands.ClientCommandTargetSelected;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.test.Commands;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.StepEngine;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class GrabCancelsSidestepTest {

	private static final int REGULAR_PUSHBACK_SQUARES = 3;

	private TestServer testServer;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
	}

	@Test
	public void grabCancelsSidestepOnBlitzWithoutGrantingSquareChoice() {
		GameState state = buildState("Grab");

		pushOnBlitz(state);

		assertNull(state.getGame().getDialogParameter(), "Neither Sidestep nor Grab must be offered");
		assertEquals(REGULAR_PUSHBACK_SQUARES, state.getGame().getFieldModel().getPushbackSquares().length);
	}

	@Test
	public void disabledOptionAllowsSidestepOnBlitz() {
		GameState state = buildState("Grab");
		state.getGame().getOptions().addOption(
			new GameOptionBoolean(GameOptionId.GRAB_CANCELS_SIDESTEP_DURING_BLITZ).setValue(false));

		pushOnBlitz(state);

		assertSkillOffered(state.getGame(), "away1", "Sidestep");
	}

	@Test
	public void sidestepIsOfferedOnBlitzWithoutGrab() {
		GameState state = buildState("Block");

		pushOnBlitz(state);

		assertSkillOffered(state.getGame(), "away1", "Sidestep");
	}

	private GameState buildState(String attackerSkill) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player("home1", player -> player.at(7, 7).stats(6, 3, 3, 5, 8).skill(attackerSkill)))
			.withTeam(false, team -> team
				.player("away1", player -> player.at(8, 7).stats(6, 3, 3, 5, 8).skill("Sidestep")))
			.build();
	}

	private void pushOnBlitz(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.BLITZ_MOVE));
		StepEngine.respond(state, new ClientCommandTargetSelected("away1"));
		TestRolls.on(state).block("pushback");
		StepEngine.respond(state, Commands.block("home1", "away1"));
		IStep step = StepEngine.respond(state, Commands.blockChoice(0));

		assertEquals(StepId.PUSHBACK, step.getId());
		assertEquals(PlayerAction.BLITZ, state.getGame().getActingPlayer().getPlayerAction());
	}

	private void assertSkillOffered(Game game, String playerId, String skillName) {
		DialogSkillUseParameter dialog = (DialogSkillUseParameter) game.getDialogParameter();
		assertEquals(playerId, dialog.getPlayerId());
		assertEquals(skillName, dialog.getSkill().getName());
	}
}
