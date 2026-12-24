package com.fumbbl.ffb.test.apothecary;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.ApothecaryStatus;
import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.ReRollSources;
import com.fumbbl.ffb.ReRolledActions;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.net.commands.ClientCommandUseReRoll;
import com.fumbbl.ffb.net.commands.ClientCommandUseReRollForTarget;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.SessionManager;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.bb2025.mutliblock.StepApothecaryMultiple;
import com.fumbbl.ffb.server.step.bb2025.shared.StepApothecary;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/**
 * Re-rolls of a failed Regeneration roll are only accepted from the coach of the injured player's team.
 */
public class RegenerationReRollSenderTest {

	private GameState state;
	private Session homeSession;
	private Session awaySession;

	@BeforeEach
	public void setUp() throws Exception {
		TestServer testServer = new TestServer();
		state = new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, t -> t
				.player("home1", p -> p.at(7, 7).stats(6, 3, 3, 5, 8))
				.player("home2", p -> p.at(7, 8).stats(6, 3, 3, 5, 8)))
			.withTeam(false, t -> t
				.player("away1", p -> p.at(8, 7).stats(6, 3, 3, 5, 8).skill("Regeneration"))
				.player("away2", p -> p.at(8, 8).stats(6, 3, 3, 5, 8).skill("Regeneration")))
			.build();
		Game game = state.getGame();
		game.setHomePlaying(false);
		game.getTurnDataAway().setReRolls(1);

		homeSession = mock(Session.class);
		awaySession = mock(Session.class);
		SessionManager sessionManager = testServer.getServer().getSessionManager();
		sessionManager.addSession(homeSession, state.getId(), "homeCoach", ClientMode.PLAYER, true,
			Collections.emptyList());
		sessionManager.addSession(awaySession, state.getId(), "awayCoach", ClientMode.PLAYER, false,
			Collections.emptyList());
	}

	@Test
	public void opponentCannotUseTheRegenerationReRollInTheSingleStep() {
		StepApothecary step = new StepApothecary(state);
		StepParameterSet parameters = new StepParameterSet();
		parameters.add(new StepParameter(StepParameterKey.APOTHECARY_MODE, ApothecaryMode.DEFENDER));
		step.init(parameters);
		step.setParameter(StepParameter.from(StepParameterKey.INJURY_RESULT, badlyHurt("away1")));
		TestRolls.on(state).general(1);
		step.start();
		assertReRollOffered();

		TestRolls.on(state).general(6);
		reRoll(step, homeSession);

		assertReRollOffered();
		assertEquals(1, state.getGame().getTurnDataAway().getReRolls());

		reRoll(step, awaySession);

		assertEquals(0, state.getGame().getTurnDataAway().getReRolls());
	}

	@Test
	public void opponentCannotUseTheRegenerationReRollInTheMultiBlockStep() {
		StepApothecaryMultiple step = multiStep(badlyHurt("away1"));
		TestRolls.on(state).general(1);
		step.start();
		assertReRollOffered();

		TestRolls.on(state).general(6);
		reRoll(step, homeSession);

		assertReRollOffered();
		assertEquals(1, state.getGame().getTurnDataAway().getReRolls());

		reRoll(step, awaySession);

		assertEquals(0, state.getGame().getTurnDataAway().getReRolls());
	}

	@Test
	public void opponentCannotUseTheRegenerationReRollForATargetInTheMultiBlockStep() {
		StepApothecaryMultiple step = multiStep(badlyHurt("away1"), badlyHurt("away2"));
		TestRolls.on(state).general(1, 1);
		step.start();
		assertReRollOffered();

		TestRolls.on(state).general(6);
		reRollForTarget(step, "away1", homeSession);

		assertReRollOffered();
		assertEquals(1, state.getGame().getTurnDataAway().getReRolls());

		reRollForTarget(step, "away1", awaySession);

		assertEquals(0, state.getGame().getTurnDataAway().getReRolls());
	}

	private StepApothecaryMultiple multiStep(InjuryResult... injuryResults) {
		StepApothecaryMultiple step = new StepApothecaryMultiple(state);
		StepParameterSet parameters = new StepParameterSet();
		parameters.add(new StepParameter(StepParameterKey.ACTING_TEAM, true));
		step.init(parameters);
		for (InjuryResult injuryResult : injuryResults) {
			step.setParameter(StepParameter.from(StepParameterKey.INJURY_RESULT, injuryResult));
		}
		return step;
	}

	private void reRoll(IStep step, Session session) {
		step.handleCommand(new ReceivedCommand(
			new ClientCommandUseReRoll(ReRolledActions.REGENERATION, ReRollSources.TEAM_RE_ROLL), session));
	}

	private void reRollForTarget(IStep step, String targetId, Session session) {
		step.handleCommand(new ReceivedCommand(
			new ClientCommandUseReRollForTarget(ReRolledActions.REGENERATION, ReRollSources.TEAM_RE_ROLL, targetId),
			session));
	}

	private void assertReRollOffered() {
		IDialogParameter dialogParameter = state.getGame().getDialogParameter();
		assertNotNull(dialogParameter, "Expected a re-roll dialog");
	}

	private InjuryResult badlyHurt(String playerId) {
		Game game = state.getGame();
		InjuryResult injuryResult = new InjuryResult();
		injuryResult.injuryContext().setInjuryType(new Block());
		injuryResult.injuryContext().setDefenderId(playerId);
		injuryResult.injuryContext().setAttackerId("home1");
		injuryResult.injuryContext()
			.setDefenderCoordinate(game.getFieldModel().getPlayerCoordinate(game.getPlayerById(playerId)));
		injuryResult.injuryContext().setApothecaryMode(ApothecaryMode.DEFENDER);
		injuryResult.injuryContext().setArmorBroken(true);
		injuryResult.injuryContext().setInjury(new PlayerState(PlayerState.BADLY_HURT));
		injuryResult.injuryContext().setSufferedInjury(new PlayerState(PlayerState.BADLY_HURT));
		injuryResult.injuryContext().setApothecaryStatus(ApothecaryStatus.NO_APOTHECARY);
		return injuryResult;
	}
}
