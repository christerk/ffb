package com.fumbbl.ffb.server.step.bb2025.ttm;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.DebugLog;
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
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.server.util.UtilServerPlayerSwoop;
import com.fumbbl.ffb.skill.bb2025.Bullseye;
import com.fumbbl.ffb.skill.bb2025.Swoop;
import com.fumbbl.ffb.util.UtilActingPlayer;
import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class StepSwoopTest {
	private final Bullseye bullseye = new Bullseye();
	private final Swoop swoop = new Swoop();
	private final Map<StepParameterKey, Object> published = new HashMap<>();

	private Player<?> thrower;
	private DialogSkillUseParameter dialog;

	private MockedStatic<UtilServerDialog> utilServerDialog;
	private MockedStatic<UtilServerGame> utilServerGame;
	private MockedStatic<UtilServerPlayerSwoop> utilServerPlayerSwoop;
	private MockedStatic<UtilActingPlayer> utilActingPlayer;
	private MockedStatic<UtilServerSteps> utilServerSteps;

	private StepSwoop step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		StepStack stepStack = mock(StepStack.class);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		Team team = mock(Team.class);
		thrower = mock(Player.class);
		Player<?> thrownPlayer = mock(Player.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(stepStack);
		doAnswer(invocation -> {
			StepParameter parameter = invocation.getArgument(0);
			return published.put(parameter.getKey(), parameter.getValue());
		}).when(stepStack).publishStepParameter(any());
		when(game.getFieldModel()).thenReturn(mock(FieldModel.class));
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(game.getActingTeam()).thenReturn(team);
		when(game.getDialogParameter()).thenAnswer(invocation -> dialog);
		when(game.getPassCoordinate()).thenReturn(new FieldCoordinate(10, 7));
		when(team.hasPlayer(any())).thenReturn(true);
		when(actingPlayer.getPlayer()).thenAnswer(invocation -> thrower);
		when(actingPlayer.getPlayerId()).thenReturn("thrower");
		when(game.getPlayerById("thrown")).thenAnswer(invocation -> thrownPlayer);
		when(thrownPlayer.getId()).thenReturn("thrown");
		when(thrownPlayer.getSkillWithProperty(NamedProperties.ttmScattersInSingleDirection)).thenReturn(swoop);

		utilServerDialog = mockStatic(UtilServerDialog.class);
		utilServerDialog.when(() -> UtilServerDialog.showDialog(any(), any(IDialogParameter.class), anyBoolean()))
			.thenAnswer(invocation -> {
				dialog = invocation.getArgument(1);
				return null;
			});
		utilServerGame = mockStatic(UtilServerGame.class);
		utilServerPlayerSwoop = mockStatic(UtilServerPlayerSwoop.class);
		utilActingPlayer = mockStatic(UtilActingPlayer.class);
		utilServerSteps = mockStatic(UtilServerSteps.class);
		givenCommandsFromCurrentCoach(true);

		StepParameterSet parameters = new StepParameterSet();
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_ID, "thrown"));
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_STATE, new PlayerState(PlayerState.PICKED_UP)));
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_HAS_BALL, false));
		parameters.add(new StepParameter(StepParameterKey.THROWN_PLAYER_COORDINATE, new FieldCoordinate(5, 7)));
		parameters.add(new StepParameter(StepParameterKey.THROW_SCATTER, true));
		parameters.add(new StepParameter(StepParameterKey.GOTO_LABEL_ON_FALL_DOWN, "label"));
		step = new StepSwoop(gameState);
		step.init(parameters);
	}

	@AfterEach
	void tearDown() {
		utilServerDialog.close();
		utilServerGame.close();
		utilServerPlayerSwoop.close();
		utilActingPlayer.close();
		utilServerSteps.close();
	}

	@Test
	void superbThrowOffersSwoopAndBullseyeInOneDialog() {
		givenThrow(PassResult.ACCURATE, true);

		step.start();

		assertEquals("thrown", dialog.getPlayerId());
		assertEquals(swoop, dialog.getSkill());
		assertEquals(bullseye, dialog.getModifyingSkill());
		assertEquals(1, dialog.getMessages().size());
	}

	@Test
	void subparThrowOffersOnlySwoop() {
		givenThrow(PassResult.INACCURATE, true);

		step.start();
		step.handleCommand(command(swoop, false));

		assertEquals(swoop, dialog.getSkill());
		assertNull(dialog.getModifyingSkill());
		assertTrue(dialog.getMessages().isEmpty());
		assertFalse(published.containsKey(StepParameterKey.USING_BULLSEYE));
	}

	@Test
	void throwerWithoutBullseyeOffersOnlySwoop() {
		givenThrow(PassResult.ACCURATE, false);

		step.start();

		assertEquals(swoop, dialog.getSkill());
		assertNull(dialog.getModifyingSkill());
	}

	@Test
	void choosingBullseyeReducesTheScatterInsteadOfSwooping() {
		givenThrow(PassResult.ACCURATE, true);

		step.start();
		step.handleCommand(command(bullseye, true));

		assertEquals(true, published.get(StepParameterKey.USING_BULLSEYE));
		assertEquals(false, published.get(StepParameterKey.USING_SWOOP));
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	@Test
	void choosingNoneDeclinesBoth() {
		givenThrow(PassResult.ACCURATE, true);

		step.start();
		step.handleCommand(command(swoop, false));

		assertEquals(false, published.get(StepParameterKey.USING_BULLSEYE));
		assertEquals(false, published.get(StepParameterKey.USING_SWOOP));
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	@Test
	void choosingSwoopDoesNotUseBullseye() {
		givenThrow(PassResult.ACCURATE, true);

		step.start();
		step.handleCommand(command(swoop, true));

		assertFalse(published.containsKey(StepParameterKey.USING_BULLSEYE));
		assertEquals(true, published.get(StepParameterKey.USING_SWOOP));
	}

	@Test
	void answersOfTheOtherCoachAreIgnored() {
		givenThrow(PassResult.ACCURATE, true);
		givenCommandsFromCurrentCoach(false);

		step.start();

		assertIgnored(command(bullseye, true));
		assertIgnored(command(swoop, true));
		assertIgnored(command(swoop, false));
	}

	@Test
	void skillsNotOfferedAreIgnored() {
		givenThrow(PassResult.INACCURATE, true);

		step.start();

		assertIgnored(command(bullseye, true));
		assertIgnored(command(null, true));
	}

	@Test
	void choiceCanNotBeChangedAfterwards() {
		givenThrow(PassResult.ACCURATE, true);
		step.start();
		step.handleCommand(command(swoop, true));
		published.clear();

		assertIgnored(command(swoop, false));
		assertIgnored(command(bullseye, true));
	}

	private void assertIgnored(ReceivedCommand command) {
		assertEquals(StepCommandStatus.UNHANDLED_COMMAND, step.handleCommand(command));
		assertTrue(published.isEmpty());
	}

	private void givenCommandsFromCurrentCoach(boolean fromCurrentCoach) {
		utilServerSteps.when(() -> UtilServerSteps.checkCommandIsFromCurrentPlayer(any(), any()))
			.thenReturn(fromCurrentCoach);
	}

	private void givenThrow(PassResult passResult, boolean hasBullseye) {
		when(thrower.getSkillWithProperty(NamedProperties.reducesTtmScatterOnSuperbThrow))
			.thenReturn(hasBullseye ? bullseye : null);
		step.setParameter(new StepParameter(StepParameterKey.PASS_RESULT, passResult));
	}

	private ReceivedCommand command(Skill skill, boolean used) {
		return new ReceivedCommand(new ClientCommandUseSkill(skill, used, "thrown", null, false), mock(Session.class));
	}
}
