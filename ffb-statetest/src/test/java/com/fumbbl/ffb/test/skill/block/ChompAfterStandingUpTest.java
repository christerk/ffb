package com.fumbbl.ffb.test.skill.block;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ChompAfterStandingUpTest {

	private static final String ATTACKER = "home1";
	private static final String DEFENDER = "away1";

	private TestServer testServer;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
	}

	@Test
	public void chompIsRolledWhenBlitzerStoodUpWithoutRollNextToTarget() {
		GameState state = buildState(6, 7, "Monstrous Mouth");

		declareBlitz(state);

		assertChomped(state, chomp(state));
	}

	@Test
	public void chompIsRolledWhenBlitzerStoodUpWithoutRollAndMovedToTarget() {
		GameState state = buildState(6, 6, "Monstrous Mouth");

		declareBlitz(state);
		StepEngine.respond(state, Commands.move(ATTACKER, new FieldCoordinate(6, 7), new FieldCoordinate(7, 7)));

		assertChomped(state, chomp(state));
	}

	@Test
	public void chompIsRolledWhenBlitzerStoodUpForFreeWithJumpUp() {
		GameState state = buildState(2, 7, "Monstrous Mouth", "Jump Up");

		declareBlitz(state);

		assertChomped(state, chomp(state));
	}

	@Test
	public void chompIsNotRolledForChompActionOfPronePlayer() {
		GameState state = buildState(6, 7, "Monstrous Mouth");

		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.CHOMP));

		assertNotChomped(state, chomp(state));
	}

	@Test
	public void chompIsNotRolledForBlockActionOfPronePlayer() {
		GameState state = buildState(6, 7, "Monstrous Mouth");

		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.BLOCK));

		assertNotChomped(state, chomp(state));
	}

	@Test
	public void chompIsNotRolledForChompActionOfPronePlayerAfterSquigRage() {
		GameState state = buildState(6, 7, "Monstrous Mouth", "Squig Rage");

		StepEngine.start(state);
		TestRolls.on(state).general(6);
		StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.SQUIG_RAGE));
		StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.CHOMP));

		assertNotChomped(state, chomp(state));
	}

	private GameState buildState(int movement, int x, String... skills) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player(ATTACKER, player -> {
					player.at(x, 7).stats(movement, 3, 3, 5, 8).state(new PlayerState(PlayerState.PRONE).changeActive(true));
					for (String skill : skills) {
						player.skill(skill);
					}
				}))
			.withTeam(false, team -> team
				.player(DEFENDER, player -> player.at(8, 7).stats(6, 3, 3, 5, 8)))
			.build();
	}

	private void declareBlitz(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.BLITZ_MOVE));
		StepEngine.respond(state, new ClientCommandTargetSelected(DEFENDER));
	}

	private IStep chomp(GameState state) {
		TestRolls.on(state).general(6);
		return StepEngine.respond(state, Commands.chomp(ATTACKER, DEFENDER));
	}

	private void assertNotChomped(GameState state, IStep step) {
		Game game = state.getGame();
		Player<?> attacker = game.getPlayerById(ATTACKER);
		Player<?> defender = game.getPlayerById(DEFENDER);

		assertNotNull(step);
		assertTrue(game.getFieldModel().notChomped(attacker, defender), "A prone player must not chomp outside a blitz");
		assertFalse(game.getFieldModel().getPlayerState(defender).isChomped(), "Defender must not be chomped");
	}

	private void assertChomped(GameState state, IStep step) {
		Game game = state.getGame();
		FieldModel fieldModel = game.getFieldModel();
		Player<?> attacker = game.getPlayerById(ATTACKER);
		Player<?> defender = game.getPlayerById(DEFENDER);

		assertNotEquals(StepId.BLOCK_ROLL, step.getId(), "Chomp must not be replaced by a regular block");
		assertFalse(fieldModel.notChomped(attacker, defender), "Defender must be chomped by the attacker");
		assertTrue(fieldModel.getPlayerState(defender).isChomped(), "Defender must be marked as chomped");
	}
}
