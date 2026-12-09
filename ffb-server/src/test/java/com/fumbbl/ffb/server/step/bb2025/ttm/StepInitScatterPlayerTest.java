package com.fumbbl.ffb.server.step.bb2025.ttm;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.MoveSquare;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.factory.DirectionFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.INamedObjectFactory;
import com.fumbbl.ffb.factory.PassResultFactory;
import com.fumbbl.ffb.factory.ReportFactory;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.report.IReport;
import com.fumbbl.ffb.report.ReportScatterPlayer;
import com.fumbbl.ffb.report.ReportSkillUse;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.step.mixed.ttm.TtmToCrowdHandler;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.skill.bb2025.Bullseye;
import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepInitScatterPlayerTest {
	private static final int NORTH = 1;
	private static final int EAST = 3;
	private static final int SOUTH = 5;
	private static final int WEST = 7;

	private static final FieldCoordinate THROWER = new FieldCoordinate(5, 7);
	private static final FieldCoordinate TARGET = new FieldCoordinate(10, 7);

	private final Bullseye bullseye = new Bullseye();

	private GameState gameState;
	private Game game;
	private FieldModel fieldModel;
	private DiceRoller diceRoller;
	private ActingPlayer actingPlayer;
	private Player<?> thrower;
	private Player<?> thrownPlayer;
	private IDialogParameter dialog;

	private MockedStatic<UtilServerDialog> utilServerDialog;
	private MockedStatic<UtilServerGame> utilServerGame;
	private MockedStatic<UtilServerSteps> utilServerSteps;

	private StepInitScatterPlayer step;

	@BeforeEach
	void setUp() {
		bullseye.postConstruct();
		gameState = mock(GameState.class);
		game = mock(Game.class);
		fieldModel = mock(FieldModel.class);
		diceRoller = mock(DiceRoller.class);
		thrower = mock(Player.class);
		thrownPlayer = mock(Player.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getDiceRoller()).thenReturn(diceRoller);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(mock(StepStack.class));

		when(game.getFieldModel()).thenReturn(fieldModel);
		doReturn(new DirectionFactory()).when(game).getFactory(FactoryType.Factory.DIRECTION);
		when(game.getPassCoordinate()).thenReturn(TARGET);
		when(game.getDialogParameter()).thenAnswer(invocation -> dialog);
		when(game.getPlayerById("thrower")).thenAnswer(invocation -> thrower);
		when(game.getPlayerById("thrown")).thenAnswer(invocation -> thrownPlayer);
		when(thrower.getId()).thenReturn("thrower");
		when(thrownPlayer.getId()).thenReturn("thrown");
		givenThrowerSkills();

		actingPlayer = new ActingPlayer(game);
		actingPlayer.setPlayerId("thrower");
		when(game.getActingPlayer()).thenReturn(actingPlayer);

		utilServerDialog = mockStatic(UtilServerDialog.class);
		utilServerDialog.when(() -> UtilServerDialog.showDialog(any(), any(), anyBoolean())).thenAnswer(invocation -> {
			dialog = invocation.getArgument(1);
			return null;
		});
		utilServerDialog.when(() -> UtilServerDialog.hideDialog(any())).thenAnswer(invocation -> {
			dialog = null;
			return null;
		});
		utilServerGame = mockStatic(UtilServerGame.class);
		utilServerSteps = mockStatic(UtilServerSteps.class);
		givenCommandsFromCurrentCoach(true);
	}

	@AfterEach
	void tearDown() {
		utilServerDialog.close();
		utilServerGame.close();
		utilServerSteps.close();
	}

	@Test
	void throwWithoutBullseyeScattersThreeTimesWithoutAsking() {
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, EAST, EAST);

		step.start();

		assertLandsAt(new FieldCoordinate(12, 6));
		assertNull(dialog);
		List<ReportScatterPlayer> scatters = reports(ReportScatterPlayer.class);
		assertEquals(1, scatters.size());
		assertArrayEquals(new int[]{NORTH, EAST, EAST}, scatters.get(0).getRolls());
		assertEquals(TARGET, scatters.get(0).getStartCoordinate());
		assertEquals(new FieldCoordinate(12, 6), scatters.get(0).getEndCoordinate());
	}

	@Test
	void superbThrowWithBullseyeScattersTwice() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, EAST);

		step.start();
		step.handleCommand(use());
		step.handleCommand(decline());
		step.handleCommand(decline());

		verify(diceRoller, times(2)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(11, 6));
		assertFalse(actingPlayer.isSkillUsed(bullseye));
	}

	@Test
	void reducedScatterIsOfferedBeforeTheFirstScatterOfASuperbThrow() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);

		step.start();

		verify(diceRoller, never()).rollScatterDirection();
		assertEquals(StepAction.CONTINUE, step.getResult().getNextAction());
		DialogSkillUseParameter parameter = (DialogSkillUseParameter) dialog;
		assertEquals("thrower", parameter.getPlayerId());
		assertEquals(SkillUse.REDUCE_TTM_SCATTER, parameter.getSkillUse());
		assertFalse(parameter.isShowNeverUse());
		assertNull(parameter.getThrownPlayerCoordinate());
	}

	@Test
	void reducedScatterAnswersOfTheOtherCoachAreIgnored() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenCommandsFromCurrentCoach(false);

		step.start();
		StepCommandStatus status = step.handleCommand(use());

		assertEquals(StepCommandStatus.UNHANDLED_COMMAND, status);
		verify(diceRoller, never()).rollScatterDirection();
		assertNotNull(dialog);
		assertTrue(reports(ReportSkillUse.class).isEmpty());
	}

	@Test
	void superbThrowScattersThreeTimesIfBullseyeIsDeclined() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, EAST, EAST);

		step.start();
		step.handleCommand(decline());
		assertEquals(SkillUse.RE_ROLL_DIRECTION, ((DialogSkillUseParameter) dialog).getSkillUse());
		step.handleCommand(decline());
		step.handleCommand(decline());
		step.handleCommand(decline());

		verify(diceRoller, times(3)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(12, 6));
	}

	@Test
	void reducedScatterIsNotOfferedIfAlreadyDecidedWithSwoop() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		step.setParameter(new StepParameter(StepParameterKey.USING_BULLSEYE, true));
		givenRolls(NORTH, EAST);

		step.start();
		assertEquals(SkillUse.RE_ROLL_DIRECTION, ((DialogSkillUseParameter) dialog).getSkillUse());
		step.handleCommand(decline());
		step.handleCommand(decline());

		verify(diceRoller, times(2)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(11, 6));
	}

	@Test
	void reducedScatterDecisionSurvivesSerialization() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, EAST);
		step.start();

		reloadStep();
		step.handleCommand(use());
		step.handleCommand(decline());
		step.handleCommand(decline());

		verify(diceRoller, times(2)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(11, 6));
	}

	@Test
	void subparThrowWithBullseyeScattersThreeTimes() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.INACCURATE);
		givenRolls(NORTH, EAST, EAST);

		step.start();
		step.handleCommand(decline());
		step.handleCommand(decline());
		step.handleCommand(decline());

		verify(diceRoller, times(3)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(12, 6));
	}

	@Test
	void reRollIsOfferedBeforeTheNextScatterIsRolled() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH);

		step.start();
		step.handleCommand(use());

		verify(diceRoller, times(1)).rollScatterDirection();
		assertEquals(StepAction.CONTINUE, step.getResult().getNextAction());
		DialogSkillUseParameter parameter = (DialogSkillUseParameter) dialog;
		assertEquals("thrower", parameter.getPlayerId());
		assertEquals(bullseye, parameter.getSkill());
		assertTrue(parameter.isShowNeverUse());
		assertEquals(1, parameter.getMessages().size());
		verify(fieldModel).add(eq(new MoveSquare(new FieldCoordinate(10, 6), 0, 0)));
		assertNull(step.getResult().getAnimation());
	}

	@Test
	void thrownPlayerIsShownInTheSquareOfTheCurrentScatterStart() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.INACCURATE);
		givenRolls(NORTH, EAST);

		step.start();
		assertEquals(TARGET, ((DialogSkillUseParameter) dialog).getThrownPlayerCoordinate());

		step.handleCommand(decline());
		assertEquals(new FieldCoordinate(10, 6), ((DialogSkillUseParameter) dialog).getThrownPlayerCoordinate());
	}

	@Test
	void reRollReplacesTheScatterAndIsNotOfferedAgain() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, SOUTH, EAST);

		step.start();
		step.handleCommand(use());
		StepCommandStatus status = step.handleCommand(use());

		assertEquals(StepCommandStatus.EXECUTE_STEP, status);
		verify(diceRoller, times(3)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(11, 8));
		assertTrue(actingPlayer.isSkillUsed(bullseye));
		assertNull(dialog);
		List<ReportScatterPlayer> scatters = reports(ReportScatterPlayer.class);
		assertEquals(2, scatters.size());
		assertArrayEquals(new int[]{SOUTH, EAST}, scatters.get(1).getRolls());
		assertEquals(TARGET, scatters.get(1).getStartCoordinate());
	}

	@Test
	void lastScatterCanBeReRolled() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, EAST, WEST);

		step.start();
		step.handleCommand(use());
		step.handleCommand(decline());
		step.handleCommand(use());

		assertLandsAt(new FieldCoordinate(9, 6));
	}

	@Test
	void decliningForTheActionRollsRemainingScattersWithoutAsking() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.INACCURATE);
		givenRolls(NORTH, EAST, EAST);

		step.start();
		step.handleCommand(command(false, true));

		assertNull(dialog);
		assertLandsAt(new FieldCoordinate(12, 6));
		List<ReportScatterPlayer> scatters = reports(ReportScatterPlayer.class);
		assertArrayEquals(new int[]{EAST, EAST}, scatters.get(1).getRolls());
		assertEquals(new FieldCoordinate(10, 6), scatters.get(1).getStartCoordinate());
	}

	@Test
	void scatterOutOfBoundsCanBeReRolled() {
		givenThrowerSkills(bullseye);
		when(game.getPassCoordinate()).thenReturn(new FieldCoordinate(10, 0));
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, SOUTH, EAST);

		step.start();
		step.handleCommand(use());

		assertEquals(2, ((DialogSkillUseParameter) dialog).getMessages().size());
		verify(fieldModel, never()).add(eq(new MoveSquare(new FieldCoordinate(10, -1), 0, 0)));

		step.handleCommand(use());

		assertLandsAt(new FieldCoordinate(11, 1));
	}

	@Test
	void acceptedScatterOutOfBoundsEndsInTheCrowd() {
		givenThrowerSkills(bullseye);
		when(game.getPassCoordinate()).thenReturn(new FieldCoordinate(10, 0));
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH);

		try (MockedConstruction<TtmToCrowdHandler> handlers = mockConstruction(TtmToCrowdHandler.class)) {
			step.start();
			step.handleCommand(use());
			step.handleCommand(decline());

			verify(diceRoller, times(1)).rollScatterDirection();
			verify(handlers.constructed().get(0)).handle(any(), any(), any(), eq(new FieldCoordinate(10, 0)), anyBoolean(),
				any());
		}
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	@Test
	void answersOfTheOtherCoachAreIgnored() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH);

		step.start();
		step.handleCommand(use());
		givenCommandsFromCurrentCoach(false);
		StepCommandStatus status = step.handleCommand(use());

		assertEquals(StepCommandStatus.UNHANDLED_COMMAND, status);
		verify(diceRoller, times(1)).rollScatterDirection();
		assertNotNull(dialog);
		assertEquals(1, reports(ReportSkillUse.class).size());
	}

	@Test
	void pendingDecisionSurvivesSerialization() {
		givenThrowerSkills(bullseye);
		givenThrow(PassResult.ACCURATE);
		givenRolls(NORTH, EAST, WEST);
		step.start();
		step.handleCommand(use());
		step.handleCommand(decline());

		reloadStep();
		step.handleCommand(use());

		verify(diceRoller, times(3)).rollScatterDirection();
		assertLandsAt(new FieldCoordinate(9, 6));
	}

	private void givenThrowerSkills(Skill... skills) {
		when(thrower.getSkillsIncludingTemporaryOnes()).thenReturn(Arrays.stream(skills).collect(Collectors.toSet()));
		when(thrower.hasSkillProperty(any())).thenAnswer(invocation ->
			Arrays.stream(skills).anyMatch(skill -> skill.hasSkillProperty(invocation.getArgument(0))));
		when(thrower.getSkillWithProperty(any())).thenAnswer(invocation ->
			Arrays.stream(skills).filter(skill -> skill.hasSkillProperty(invocation.getArgument(0))).findFirst().orElse(null));
	}

	private void givenThrow(PassResult passResult) {
		StepParameterSet parameters = new StepParameterSet();
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_ID, "thrown"));
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_STATE, new PlayerState(PlayerState.PICKED_UP)));
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_HAS_BALL, false));
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_COORDINATE, THROWER));
		parameters.add(new StepParameter(StepParameterKey.THROW_SCATTER, true));
		step = new StepInitScatterPlayer(gameState);
		step.init(parameters);
		step.setParameter(new StepParameter(StepParameterKey.PASS_RESULT, passResult));
	}

	private void givenRolls(Integer first, Integer... others) {
		when(diceRoller.rollScatterDirection()).thenReturn(first, others);
	}

	private void givenCommandsFromCurrentCoach(boolean fromCurrentCoach) {
		utilServerSteps.when(() -> UtilServerSteps.checkCommandIsFromCurrentPlayer(any(), any()))
			.thenReturn(fromCurrentCoach);
	}

	private void reloadStep() {
		IFactorySource source = mock(IFactorySource.class);
		when(source.forContext(any())).thenReturn(source);
		doReturn(mock(INamedObjectFactory.class)).when(source).getFactory(any());
		doReturn(mock(ReportFactory.class)).when(source).getFactory(FactoryType.Factory.REPORT);
		doReturn(new PassResultFactory()).when(source).getFactory(FactoryType.Factory.PASS_RESULT);
		step.getResult().reset();
		step = new StepInitScatterPlayer(gameState).initFrom(source, step.toJsonValue());
	}

	private ReceivedCommand use() {
		return command(true, false);
	}

	private ReceivedCommand decline() {
		return command(false, false);
	}

	private ReceivedCommand command(boolean used, boolean neverUse) {
		return new ReceivedCommand(new ClientCommandUseSkill(bullseye, used, "thrower", null, neverUse),
			mock(Session.class));
	}

	private void assertLandsAt(FieldCoordinate coordinate) {
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertEquals(coordinate, step.getResult().getAnimation().getEndCoordinate());
		verify(fieldModel, times(2)).setPlayerCoordinate(thrownPlayer, coordinate);
	}

	private <T extends IReport> List<T> reports(Class<T> type) {
		return Arrays.stream(step.getResult().getReportList().getReports()).filter(type::isInstance).map(type::cast)
			.collect(Collectors.toList());
	}
}
