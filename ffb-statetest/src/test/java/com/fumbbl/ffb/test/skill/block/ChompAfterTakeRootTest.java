package com.fumbbl.ffb.test.skill.block;

import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.net.commands.ClientCommandTargetSelected;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ChompAfterTakeRootTest {

	private static final String ATTACKER = "home1";
	private static final String DEFENDER = "away1";

	private TestServer testServer;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
	}

	@Test
	public void chompIsRolledWhenBlitzerFailedTakeRoot() {
		GameState state = new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player(ATTACKER, player -> player.at(7, 7).stats(6, 3, 3, 5, 8).skill("Monstrous Mouth").skill("Take Root")))
			.withTeam(false, team -> team
				.player(DEFENDER, player -> player.at(8, 7).stats(6, 3, 3, 5, 8)))
			.build();
		Game game = state.getGame();
		FieldModel fieldModel = game.getFieldModel();
		Player<?> attacker = game.getPlayerById(ATTACKER);
		Player<?> defender = game.getPlayerById(DEFENDER);

		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.BLITZ_MOVE));
		TestRolls.on(state).general(1);
		StepEngine.respond(state, new ClientCommandTargetSelected(DEFENDER));

		assertTrue(fieldModel.getPlayerState(attacker).isRooted(), "Blitzer must be rooted by the failed Take Root roll");
		// the client offers the block actions, Chomp included, for a blitz move only
		assertEquals(PlayerAction.BLITZ_MOVE, game.getActingPlayer().getPlayerAction(),
			"A rooted blitzer must stay in the blitz move");

		TestRolls.on(state).general(6);
		IStep step = StepEngine.respond(state, Commands.chomp(ATTACKER, DEFENDER));

		assertNotEquals(StepId.BLOCK_ROLL, step.getId(), "Chomp must not be replaced by a regular block");
		assertFalse(fieldModel.notChomped(attacker, defender), "Defender must be chomped by the attacker");
		assertTrue(fieldModel.getPlayerState(defender).isChomped(), "Defender must be marked as chomped");
	}
}
