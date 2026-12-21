package com.fumbbl.ffb.server.step.bb2025.shared;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameResult;
import com.fumbbl.ffb.model.InducementSet;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.TeamResult;
import com.fumbbl.ffb.model.TurnData;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.model.DropPlayerContext;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepResult;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.bb2025.inducements.StepThrowARock;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.server.util.UtilServerInducementUse;
import com.fumbbl.ffb.server.util.UtilServerInjury;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Players hit by a rock (stalling or prayer) are dropped without getting the chance to use Steady Footing.
 */
class RockBypassesSteadyFootingTest {

	private static final String PLAYER_ID = "player";

	private GameState gameState;
	private Game game;
	private Player<?> player;
	private InjuryResult injuryResult;
	private MockedStatic<UtilServerGame> utilServerGame;
	private MockedStatic<UtilServerInjury> utilServerInjury;
	private MockedStatic<UtilServerInducementUse> utilServerInducementUse;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		game = mock(Game.class);
		player = mock(Player.class);
		injuryResult = mock(InjuryResult.class);
		FieldModel fieldModel = mock(FieldModel.class);
		DiceRoller diceRoller = mock(DiceRoller.class);
		Team team = mock(Team.class);
		TurnData turnData = mock(TurnData.class);
		InducementSet inducementSet = mock(InducementSet.class);
		GameResult gameResult = mock(GameResult.class);
		TeamResult teamResult = mock(TeamResult.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getDiceRoller()).thenReturn(diceRoller);
		when(diceRoller.rollDice(6)).thenReturn(6);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getTeamHome()).thenReturn(team);
		when(game.getTurnData()).thenReturn(turnData);
		when(game.getTurnDataAway()).thenReturn(turnData);
		when(turnData.getTurnNr()).thenReturn(1);
		when(turnData.getInducementSet()).thenReturn(inducementSet);
		when(game.getGameResult()).thenReturn(gameResult);
		when(gameResult.getTeamResultHome()).thenReturn(teamResult);
		when(team.hasPlayer(player)).thenReturn(true);
		when(team.getPlayers()).thenReturn(new Player<?>[]{player});
		when(player.getId()).thenReturn(PLAYER_ID);
		when(fieldModel.getPlayerCoordinate(player)).thenReturn(new FieldCoordinate(10, 7));
		when(fieldModel.getPlayerState(player)).thenReturn(new PlayerState(PlayerState.STANDING));

		utilServerGame = mockStatic(UtilServerGame.class);
		utilServerInducementUse = mockStatic(UtilServerInducementUse.class);
		utilServerInjury = mockStatic(UtilServerInjury.class);
		utilServerInjury.when(() -> UtilServerInjury.handleInjury(any(), any(), any(), any(), any(), any(), any(), any()))
			.thenReturn(injuryResult);
	}

	@AfterEach
	void tearDown() {
		utilServerGame.close();
		utilServerInducementUse.close();
		utilServerInjury.close();
	}

	@Test
	void stallingPlayerIsDroppedDirectly() {
		IStep step = mock(IStep.class);
		when(step.getGameState()).thenReturn(gameState);
		when(step.getResult()).thenReturn(new StepResult());

		new StallingExtension().handleStaller(step, player);

		ArgumentCaptor<StepParameter> parameter = ArgumentCaptor.forClass(StepParameter.class);
		verify(step).publishParameter(parameter.capture());
		assertDropped(parameter.getValue(), ApothecaryMode.HIT_PLAYER);
	}

	@Test
	void playerHitDueToPrayerIsDroppedDirectly() {
		StepStack stepStack = mock(StepStack.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		InducementTypeFactory factory = mock(InducementTypeFactory.class);
		InducementType inducementType = mock(InducementType.class);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(stepStack);
		doReturn(factory).when(game).getFactory(FactoryType.Factory.INDUCEMENT_TYPE);
		when(factory.allTypes()).thenReturn(Collections.singletonList(inducementType));
		when(inducementType.hasUsage(Usage.THROW_ROCK)).thenReturn(true);

		new StepThrowARock(gameState).start();

		ArgumentCaptor<StepParameter> parameter = ArgumentCaptor.forClass(StepParameter.class);
		verify(stepStack).publishStepParameter(parameter.capture());
		assertDropped(parameter.getValue(), ApothecaryMode.DEFENDER);
	}

	private void assertDropped(StepParameter parameter, ApothecaryMode apothecaryMode) {
		assertEquals(StepParameterKey.DROP_PLAYER_CONTEXT, parameter.getKey());
		DropPlayerContext context = (DropPlayerContext) parameter.getValue();
		assertEquals(injuryResult, context.getInjuryResult());
		assertEquals(PLAYER_ID, context.getPlayerId());
		assertEquals(apothecaryMode, context.getApothecaryMode());
	}
}
