package com.fumbbl.ffb.test.block;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.net.commands.ClientCommandTargetSelected;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.test.Commands;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.StepEngine;
import com.fumbbl.ffb.test.TestServer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class SelfBlockRejectedTest {

	private static final String ATTACKER = "home1";
	private static final String DEFENDER = "away1";

	private TestServer testServer;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
	}

	@Test
	public void blitzIgnoresBlockAgainstBlitzerIn2016() {
		assertBlitzIgnoresSelfBlock("BB2016");
	}

	@Test
	public void blitzIgnoresBlockAgainstBlitzerIn2020() {
		assertBlitzIgnoresSelfBlock("BB2020");
	}

	@Test
	public void blitzIgnoresBlockAgainstBlitzerIn2025() {
		assertBlitzIgnoresSelfBlock("BB2025");
	}

	@Test
	public void blockActionIgnoresBlockAgainstBlockerIn2016() {
		assertBlockActionIgnoresSelfBlock("BB2016");
	}

	@Test
	public void blockActionIgnoresBlockAgainstBlockerIn2020() {
		assertBlockActionIgnoresSelfBlock("BB2020");
	}

	@Test
	public void blockActionIgnoresBlockAgainstBlockerIn2025() {
		assertBlockActionIgnoresSelfBlock("BB2025");
	}

	@Test
	public void blitzAfterMovingIgnoresBlockAgainstBlitzerIn2016() {
		assertBlitzIgnoresSelfBlock("BB2016", true);
	}

	@Test
	public void blitzAfterMovingIgnoresBlockAgainstBlitzerIn2020() {
		assertBlitzIgnoresSelfBlock("BB2020", true);
	}

	@Test
	public void blitzAfterMovingIgnoresBlockAgainstBlitzerIn2025() {
		assertBlitzIgnoresSelfBlock("BB2025", true);
	}

	private void assertBlitzIgnoresSelfBlock(String rulesVersion) {
		assertBlitzIgnoresSelfBlock(rulesVersion, false);
	}

	private void assertBlitzIgnoresSelfBlock(String rulesVersion, boolean moveFirst) {
		GameState state = buildState(rulesVersion, moveFirst ? 6 : 7);
		StepEngine.start(state);
		IStep step = StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.BLITZ_MOVE));
		if (!"BB2016".equals(rulesVersion)) {
			step = StepEngine.respond(state, new ClientCommandTargetSelected(DEFENDER));
		}
		if (moveFirst) {
			step = StepEngine.respond(state, Commands.move(ATTACKER, new FieldCoordinate(6, 7), new FieldCoordinate(7, 7)));
		}
		StepId waitingStep = step.getId();

		step = StepEngine.respond(state, Commands.block(ATTACKER, ATTACKER));

		assertEquals(waitingStep, step.getId(), "A block against the blitzer must be ignored");
		assertNull(state.getGame().getDefenderId(), "The blitzer must not become the defender");

		step = StepEngine.respond(state, Commands.block(ATTACKER, DEFENDER));

		assertEquals(StepId.BLOCK_ROLL, step.getId(), "The blitz must still be able to block the opponent");
		assertEquals(DEFENDER, state.getGame().getDefenderId());
	}

	private void assertBlockActionIgnoresSelfBlock(String rulesVersion) {
		GameState state = buildState(rulesVersion, 7);
		StepEngine.start(state);
		IStep step = StepEngine.respond(state, Commands.selectPlayer(ATTACKER, PlayerAction.BLOCK));
		StepId waitingStep = step.getId();

		step = StepEngine.respond(state, Commands.block(ATTACKER, ATTACKER));

		assertEquals(waitingStep, step.getId(), "A block against the blocker must be ignored");
		assertNull(state.getGame().getDefenderId(), "The blocker must not become the defender");

		step = StepEngine.respond(state, Commands.block(ATTACKER, DEFENDER));

		assertEquals(StepId.BLOCK_ROLL, step.getId(), "The block action must still be able to block the opponent");
		assertEquals(DEFENDER, state.getGame().getDefenderId());
	}

	private GameState buildState(String rulesVersion, int attackerX) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule(rulesVersion)
			.withTeam(true, team -> team
				.player(ATTACKER, player -> player.at(attackerX, 7).stats(6, 3, 3, 5, 8)))
			.withTeam(false, team -> team
				.player(DEFENDER, player -> player.at(8, 7).stats(6, 3, 3, 5, 8)))
			.build();
	}
}
