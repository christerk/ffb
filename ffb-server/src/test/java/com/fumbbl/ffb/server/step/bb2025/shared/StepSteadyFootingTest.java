package com.fumbbl.ffb.server.step.bb2025.shared;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.model.DropPlayerContext;
import com.fumbbl.ffb.server.model.SteadyFootingContext;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.mixed.pass.state.PassState;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.skill.bb2025.SteadyFooting;
import com.fumbbl.ffb.util.UtilCards;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * Steady Footing is only offered during the player's own activation.
 */
class StepSteadyFootingTest {

	private static final String PLAYER_ID = "player";
	private static final String OTHER_PLAYER_ID = "otherPlayer";

	private final List<StepParameter> publishedParameters = new ArrayList<>();
	private final DropPlayerContext dropPlayerContext =
		new DropPlayerContext(null, PLAYER_ID, ApothecaryMode.ATTACKER, true);
	private final PassState passState = new PassState();

	private Game game;
	private ActingPlayer actingPlayer;
	private MockedStatic<UtilCards> utilCards;
	private MockedStatic<UtilServerDialog> utilServerDialog;
	private StepSteadyFooting step;

	@BeforeEach
	void setUp() {
		Skill steadyFooting = new SteadyFooting();
		steadyFooting.postConstruct();
		GameState gameState = mock(GameState.class);
		game = mock(Game.class);
		actingPlayer = mock(ActingPlayer.class);
		FieldModel fieldModel = mock(FieldModel.class);
		Team team = mock(Team.class);
		Player<?> player = mock(Player.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		StepStack stepStack = mock(StepStack.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getPassState()).thenReturn(passState);
		when(gameState.getStepStack()).thenReturn(stepStack);
		doAnswer(invocation -> publishedParameters.add(invocation.getArgument(0)))
			.when(stepStack).publishStepParameter(any());
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(game.getActingTeam()).thenReturn(team);
		when(game.getPlayerById(PLAYER_ID)).thenAnswer(invocation -> player);
		when(player.getId()).thenReturn(PLAYER_ID);
		when(player.getSkillWithProperty(NamedProperties.canAvoidFallingDown)).thenReturn(steadyFooting);
		when(fieldModel.getPlayerState(player)).thenReturn(new PlayerState(PlayerState.FALLING));

		utilCards = mockStatic(UtilCards.class);
		utilCards.when(() -> UtilCards.getSkillWithProperty(player, NamedProperties.canAvoidFallingDown))
			.thenReturn(Optional.of(steadyFooting));
		utilServerDialog = mockStatic(UtilServerDialog.class);

		step = new StepSteadyFooting(gameState);
		step.setParameter(StepParameter.from(StepParameterKey.STEADY_FOOTING_CONTEXT,
			new SteadyFootingContext(dropPlayerContext)));
	}

	@AfterEach
	void tearDown() {
		utilCards.close();
		utilServerDialog.close();
	}

	@Test
	void isOfferedToActingPlayerDuringRegularTurn() {
		start(TurnMode.REGULAR, PLAYER_ID);

		assertOffered();
	}

	@Test
	void isOfferedToActingPlayerDuringBlitzTurn() {
		start(TurnMode.BLITZ, PLAYER_ID);

		assertOffered();
	}

	@Test
	void isNotOfferedToPlayerThatIsNotActing() {
		start(TurnMode.REGULAR, OTHER_PLAYER_ID);

		assertFellOver();
	}

	@Test
	void isNotOfferedWithoutActingPlayer() {
		start(TurnMode.REGULAR, null);

		assertFellOver();
	}

	@Test
	void isNotOfferedDuringPassBlock() {
		start(TurnMode.PASS_BLOCK, PLAYER_ID);

		assertFellOver();
	}

	@Test
	void isNotOfferedDuringDumpOffPassBlock() {
		start(TurnMode.DUMP_OFF_PASS_BLOCK, PLAYER_ID);

		assertFellOver();
	}

	@Test
	void isNotOfferedDuringKickoffReturn() {
		start(TurnMode.KICKOFF_RETURN, PLAYER_ID);

		assertFellOver();
	}

	@Test
	void isOfferedToOriginalBombardierHitByTheirBomb() {
		passState.setOriginalBombardier(PLAYER_ID);

		start(TurnMode.BOMB_HOME, PLAYER_ID);

		assertOffered();
	}

	@Test
	void isNotOfferedToPlayerThrowingTheBombBack() {
		passState.setOriginalBombardier(OTHER_PLAYER_ID);

		start(TurnMode.BOMB_HOME, PLAYER_ID);

		assertFellOver();
	}

	private void start(TurnMode turnMode, String actingPlayerId) {
		when(game.getTurnMode()).thenReturn(turnMode);
		when(actingPlayer.getPlayerId()).thenReturn(actingPlayerId);
		step.start();
	}

	private void assertOffered() {
		utilServerDialog.verify(() -> UtilServerDialog.showDialog(any(), any(), anyBoolean()));
		assertEquals(StepAction.CONTINUE, step.getResult().getNextAction());
		assertTrue(publishedParameters.isEmpty());
	}

	private void assertFellOver() {
		utilServerDialog.verify(() -> UtilServerDialog.showDialog(any(), any(), anyBoolean()), never());
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertTrue(publishedParameters.stream().anyMatch(parameter ->
			parameter.getKey() == StepParameterKey.DROP_PLAYER_CONTEXT && parameter.getValue() == dropPlayerContext));
	}
}
