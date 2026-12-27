package com.fumbbl.ffb.test.command;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.ConcedeGameStatus;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerChoiceMode;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.ReRollSource;
import com.fumbbl.ffb.ReRollSources;
import com.fumbbl.ffb.ReRolledAction;
import com.fumbbl.ffb.ReRolledActions;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.dialog.DialogConcedeGameParameter;
import com.fumbbl.ffb.dialog.DialogReRollForTargetsPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.model.BlockTarget;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.NetCommand;
import com.fumbbl.ffb.net.commands.ClientCommandConcedeGame;
import com.fumbbl.ffb.net.commands.ClientCommandUseReRoll;
import com.fumbbl.ffb.net.commands.ClientCommandUseReRollForTarget;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.SessionManager;
import com.fumbbl.ffb.server.step.AbstractStepWithReRoll;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepException;
import com.fumbbl.ffb.server.step.StepFactory;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.util.UtilServerReRoll;
import com.fumbbl.ffb.test.Commands;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * The commands handled by the base classes of the steps are only accepted from the coach who is asked and only if they
 * answer the current question. This applies to 2025 only, the other rulesets keep accepting them.
 */
class CommandSenderTest {

	private static final String BB2025 = "BB2025";

	private final Session homeSession = mock(Session.class);
	private final Session awaySession = mock(Session.class);

	private GameState state;
	private Game game;

	private void setUp(String rule) throws Exception {
		TestServer testServer = new TestServer();
		state = new GameStateBuilder(testServer.getGameState())
			.withRule(rule)
			.withTeam(true, team -> team
				.player("home1", player -> player.at(7, 7).stats(6, 3, 3, 5, 8).skill("Bone Head").skill("Wrestle")
					.skill("Dauntless")))
			.withTeam(false, team -> team
				.player("away1", player -> player.at(8, 7).stats(6, 5, 3, 5, 8).skill("Wrestle").skill("Foul Appearance"))
				.player("away2", player -> player.at(8, 8).stats(6, 5, 3, 5, 8).skill("Foul Appearance")))
			.build();
		game = state.getGame();
		game.setHomePlaying(true);
		game.setTurnMode(TurnMode.REGULAR);
		game.setConcessionPossible(true);
		game.getTurnDataHome().setReRolls(2);
		game.getActingPlayer().setPlayerId("home1");
		game.getActingPlayer().setPlayerAction(PlayerAction.BLOCK);
		game.setDefenderId("away1");

		SessionManager sessionManager = testServer.getServer().getSessionManager();
		sessionManager.addSession(homeSession, state.getId(), "homeCoach", ClientMode.PLAYER, true,
			Collections.emptyList());
		sessionManager.addSession(awaySession, state.getId(), "awayCoach", ClientMode.PLAYER, false,
			Collections.emptyList());
	}

	// re-rolls

	@Test
	void opponentCanNotDeclineTheReRoll() throws Exception {
		setUp(BB2025);
		IStep step = failedBoneHead();

		assertIgnored(step, new ClientCommandUseReRoll(boneHead(), null), awaySession);
	}

	@Test
	void opponentCanNotUseTheReRoll() throws Exception {
		setUp(BB2025);
		IStep step = failedBoneHead();
		TestRolls.on(state).general(6);

		assertIgnored(step, new ClientCommandUseReRoll(boneHead(), ReRollSources.TEAM_RE_ROLL), awaySession);
		assertEquals(2, game.getTurnDataHome().getReRolls());
	}

	@Test
	void askedCoachUsesTheReRoll() throws Exception {
		setUp(BB2025);
		IStep step = failedBoneHead();
		TestRolls.on(state).general(6);

		assertEquals(StepCommandStatus.EXECUTE_STEP,
			send(step, new ClientCommandUseReRoll(boneHead(), ReRollSources.TEAM_RE_ROLL), homeSession));
		assertEquals(1, game.getTurnDataHome().getReRolls());
	}

	@Test
	void reRollOf2020IsStillAcceptedFromEitherCoach() throws Exception {
		setUp("BB2020");
		IStep step = failedBoneHead();

		assertEquals(StepCommandStatus.EXECUTE_STEP,
			send(step, new ClientCommandUseReRoll(boneHead(), null), awaySession));
	}

	@Test
	void singleUseReRollPlayerChoiceOfTheActingCoachIsIgnored() throws Exception {
		checkSingleUseReRollPlayerChoiceIsIgnored(true);
	}

	@Test
	void singleUseReRollPlayerChoiceOfTheOpponentIsIgnored() throws Exception {
		checkSingleUseReRollPlayerChoiceIsIgnored(false);
	}

	private void checkSingleUseReRollPlayerChoiceIsIgnored(boolean home) throws Exception {
		setUp(BB2025);
		IStep step = failedBoneHead();

		assertIgnored(step, Commands.playerChoice(PlayerChoiceMode.LORD_OF_CHAOS), home ? homeSession : awaySession);
	}

	@Test
	void singleUseReRollPlayerChoiceIsIgnoredByReRollSteps() throws Exception {
		setUp(BB2025);
		StepFactory stepFactory = new StepFactory(state);
		List<StepId> executed = new ArrayList<>();
		int checked = 0;
		for (StepId stepId : StepId.values()) {
			IStep step;
			try {
				step = stepFactory.forStepId(stepId);
			} catch (StepException notPartOfTheRules) {
				continue;
			}
			if (step instanceof AbstractStepWithReRoll) {
				checked++;
				if (send(step, Commands.playerChoice(PlayerChoiceMode.LORD_OF_CHAOS), homeSession)
					!= StepCommandStatus.UNHANDLED_COMMAND) {
					executed.add(stepId);
				}
			}
		}
		assertTrue(checked > 0);
		// these accept a player choice of any mode themselves, see 7.4 and 6.12 in bb2025-step-input-validation-plan
		assertEquals(Arrays.asList(StepId.BALEFUL_HEX, StepId.CATCH_SCATTER_THROW_IN), executed);
	}

	@Test
	void singleUseReRollPlayerChoiceOf2020IsStillAccepted() throws Exception {
		setUp("BB2020");
		IStep step = failedBoneHead();

		assertEquals(StepCommandStatus.EXECUTE_STEP,
			send(step, Commands.playerChoice(PlayerChoiceMode.LORD_OF_CHAOS), homeSession));
	}

	@Test
	void reRollSkillThePlayerDoesNotHaveFails() throws Exception {
		setUp(BB2025);
		IStep step = step(StepId.BONE_HEAD);

		assertFalse(UtilServerReRoll.useReRoll(step, ReRollSources.HALFLING_LUCK, game.getPlayerById("home1")));
	}

	// multiple block

	@Test
	void opponentCanNotAnswerTheFoulAppearanceReRollForATarget() throws Exception {
		checkOpponentCanNotAnswerTheReRollForATarget(StepId.FOUL_APPEARANCE_MULTIPLE);
	}

	@Test
	void opponentCanNotAnswerTheDauntlessReRollForATarget() throws Exception {
		checkOpponentCanNotAnswerTheReRollForATarget(StepId.DAUNTLESS_MULTIPLE);
	}

	private void checkOpponentCanNotAnswerTheReRollForATarget(StepId stepId) throws Exception {
		setUp(BB2025);
		IStep step = failedMultipleRoll(stepId);

		assertIgnored(step, forTarget(stepId, null, null), awaySession);
		assertIgnored(step, forTarget(stepId, ReRollSources.TEAM_RE_ROLL, "away1"), awaySession);
		assertIgnored(step, Commands.playerChoice(PlayerChoiceMode.LORD_OF_CHAOS), homeSession);
		assertEquals(2, game.getTurnDataHome().getReRolls());
	}

	@Test
	void actingCoachUsesTheFoulAppearanceReRollForATarget() throws Exception {
		checkActingCoachUsesTheReRollForATarget(StepId.FOUL_APPEARANCE_MULTIPLE);
	}

	@Test
	void actingCoachUsesTheDauntlessReRollForATarget() throws Exception {
		checkActingCoachUsesTheReRollForATarget(StepId.DAUNTLESS_MULTIPLE);
	}

	private void checkActingCoachUsesTheReRollForATarget(StepId stepId) throws Exception {
		setUp(BB2025);
		IStep step = failedMultipleRoll(stepId);
		TestRolls.on(state).general(6);

		assertEquals(StepCommandStatus.EXECUTE_STEP,
			send(step, forTarget(stepId, ReRollSources.TEAM_RE_ROLL, "away1"), homeSession));
		assertEquals(1, game.getTurnDataHome().getReRolls());
	}

	// skills

	@Test
	void opponentCanNotAnswerTheSkillQuestion() throws Exception {
		setUp(BB2025);
		IStep step = wrestle();
		assertAsked("home1");

		assertIgnored(step, useSkill("Wrestle", false, "home1"), awaySession);
		send(step, useSkill("Wrestle", false, "home1"), homeSession);
		step.repeat();
		assertAsked("away1");

		assertIgnored(step, useSkill("Wrestle", false, "away1"), homeSession);
		assertEquals(StepCommandStatus.EXECUTE_STEP, send(step, useSkill("Wrestle", true, "away1"), awaySession));
	}

	@Test
	void answerForAnotherPlayerIsIgnored() throws Exception {
		setUp(BB2025);
		IStep step = wrestle();

		assertIgnored(step, useSkill("Wrestle", true, "away1"), homeSession);
	}

	@Test
	void skillWithoutQuestionIsIgnored() throws Exception {
		setUp(BB2025);
		IStep step = step(StepId.WRESTLE);

		assertIgnored(step, useSkill("Wrestle", true, "home1"), homeSession);
	}

	@Test
	void skillOf2020IsStillAcceptedFromEitherCoach() throws Exception {
		setUp("BB2020");
		IStep step = wrestle();

		assertEquals(StepCommandStatus.EXECUTE_STEP, send(step, useSkill("Wrestle", false, "home1"), awaySession));
	}

	@Test
	void skillWithoutBehaviourIsIgnoredIn2016() throws Exception {
		checkSkillWithoutBehaviourIsIgnored("BB2016");
	}

	@Test
	void skillWithoutBehaviourIsIgnoredIn2020() throws Exception {
		checkSkillWithoutBehaviourIsIgnored("BB2020");
	}

	@Test
	void skillWithoutBehaviourIsIgnoredIn2025() throws Exception {
		checkSkillWithoutBehaviourIsIgnored(BB2025);
	}

	private void checkSkillWithoutBehaviourIsIgnored(String rule) throws Exception {
		setUp(rule);
		IStep step = wrestle();

		assertIgnored(step, useSkill("Block", true, "home1"), homeSession);
	}

	// concession

	@Test
	void concessionAnswerOfTheActingCoachDoesNotCloseAnotherDialog() throws Exception {
		checkConcessionAnswerDoesNotCloseAnotherDialog(true);
	}

	@Test
	void concessionAnswerOfTheOpponentDoesNotCloseAnotherDialog() throws Exception {
		checkConcessionAnswerDoesNotCloseAnotherDialog(false);
	}

	private void checkConcessionAnswerDoesNotCloseAnotherDialog(boolean home) throws Exception {
		setUp(BB2025);
		IStep step = failedBoneHead();

		assertIgnored(step, concede(ConcedeGameStatus.DENIED), home ? homeSession : awaySession);
	}

	@Test
	void concessionHasToBeRequestedFirst() throws Exception {
		setUp(BB2025);
		IStep step = step(StepId.BONE_HEAD);

		assertIgnored(step, concede(ConcedeGameStatus.CONFIRMED), homeSession);
		assertFalse(game.getGameResult().getTeamResultHome().hasConceded());
	}

	@Test
	void opponentCanNotAnswerTheConcessionRequest() throws Exception {
		setUp(BB2025);
		IStep step = step(StepId.BONE_HEAD);
		send(step, concede(ConcedeGameStatus.REQUESTED), homeSession);
		assertTrue(game.getDialogParameter() instanceof DialogConcedeGameParameter);

		assertIgnored(step, concede(ConcedeGameStatus.DENIED), awaySession);
		assertIgnored(step, concede(ConcedeGameStatus.CONFIRMED), awaySession);
		assertTrue(game.isConcessionPossible());
	}

	@Test
	void requestingCoachAnswersTheConcessionRequest() throws Exception {
		setUp(BB2025);
		IStep step = step(StepId.BONE_HEAD);
		send(step, concede(ConcedeGameStatus.REQUESTED), homeSession);
		send(step, concede(ConcedeGameStatus.DENIED), homeSession);
		assertNull(game.getDialogParameter());
		assertFalse(game.getGameResult().getTeamResultHome().hasConceded());

		send(step, concede(ConcedeGameStatus.REQUESTED), homeSession);
		send(step, concede(ConcedeGameStatus.CONFIRMED), homeSession);
		assertTrue(game.getGameResult().getTeamResultHome().hasConceded());
	}

	@Test
	void concessionAnswerOf2020IsStillAcceptedWithoutRequest() throws Exception {
		setUp("BB2020");
		IStep step = failedBoneHead();

		send(step, concede(ConcedeGameStatus.DENIED), awaySession);

		assertNull(game.getDialogParameter());
	}

	private IStep step(StepId stepId, StepParameter... parameters) {
		StepParameterSet parameterSet = new StepParameterSet();
		Arrays.stream(parameters).forEach(parameterSet::add);
		if (stepId == StepId.BONE_HEAD || stepId == StepId.FOUL_APPEARANCE_MULTIPLE) {
			parameterSet.add(StepParameter.from(StepParameterKey.GOTO_LABEL_ON_FAILURE, "failure"));
		}
		return new StepFactory(state).create(stepId, null, parameterSet);
	}

	private IStep failedBoneHead() {
		IStep step = step(StepId.BONE_HEAD);
		TestRolls.on(state).general(1);
		step.start();
		assertNotNull(game.getDialogParameter());
		return step;
	}

	private IStep failedMultipleRoll(StepId stepId) {
		PlayerState standing = new PlayerState(PlayerState.STANDING).changeActive(true);
		IStep step = step(stepId, StepParameter.from(StepParameterKey.BLOCK_TARGETS,
			Arrays.asList(new BlockTarget("away1", null, standing), new BlockTarget("away2", null, standing))));
		TestRolls.on(state).general(1, 1);
		step.start();
		assertTrue(game.getDialogParameter() instanceof DialogReRollForTargetsPropertiesParameter);
		return step;
	}

	private IStep wrestle() {
		IStep step = step(StepId.WRESTLE);
		step.setParameter(StepParameter.from(StepParameterKey.OLD_DEFENDER_STATE,
			new PlayerState(PlayerState.STANDING).changeActive(true)));
		step.start();
		return step;
	}

	private void assertAsked(String playerId) {
		assertEquals(playerId, ((DialogSkillUseParameter) game.getDialogParameter()).getPlayerId());
	}

	private ReRolledAction boneHead() {
		return ReRolledActions.BONE_HEAD;
	}

	private ClientCommandUseReRollForTarget forTarget(StepId stepId, ReRollSource source, String targetId) {
		ReRolledAction action = stepId == StepId.DAUNTLESS_MULTIPLE ? ReRolledActions.DAUNTLESS
			: ReRolledActions.FOUL_APPEARANCE;
		return new ClientCommandUseReRollForTarget(action, source, targetId);
	}

	private ClientCommandUseSkill useSkill(String name, boolean use, String playerId) {
		Skill skill = game.<SkillFactory>getFactory(FactoryType.Factory.SKILL).forName(name);
		return new ClientCommandUseSkill(skill, use, playerId, null, false);
	}

	private ClientCommandConcedeGame concede(ConcedeGameStatus status) {
		return new ClientCommandConcedeGame(status);
	}

	private StepCommandStatus send(IStep step, NetCommand command, Session session) {
		return step.handleCommand(new ReceivedCommand(command, session));
	}

	private void assertIgnored(IStep step, NetCommand command, Session session) {
		Object dialog = game.getDialogParameter();
		assertEquals(StepCommandStatus.UNHANDLED_COMMAND, send(step, command, session));
		assertSame(dialog, game.getDialogParameter());
	}
}
