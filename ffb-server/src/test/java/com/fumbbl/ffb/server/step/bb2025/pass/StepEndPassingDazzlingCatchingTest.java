package com.fumbbl.ffb.server.step.bb2025.pass;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.factory.MechanicsFactory;
import com.fumbbl.ffb.mechanics.GameMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.mechanics.bb2025.SppMechanic;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameResult;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.PlayerResult;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.PrayerState;
import com.fumbbl.ffb.server.factory.SequenceGeneratorFactory;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.generator.EndPlayerAction;
import com.fumbbl.ffb.server.step.generator.SequenceGenerator;
import com.fumbbl.ffb.server.step.mixed.pass.state.PassState;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.util.UtilPlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepEndPassingDazzlingCatchingTest {
	private static final String THROWER_ID = "thrower";
	private static final String CATCHER_ID = "catcher";
	private static final String TEAM_ID = "team";

	private Game game;
	private PlayerResult catcherResult;
	private MockedStatic<UtilServerDialog> utilServerDialog;
	private MockedStatic<UtilPlayer> utilPlayer;
	private StepEndPassing step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		game = mock(Game.class);
		FieldModel fieldModel = mock(FieldModel.class);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		Player<?> thrower = mock(Player.class);
		Player<?> catcher = mock(Player.class);
		Team team = mock(Team.class);
		GameResult gameResult = mock(GameResult.class);
		catcherResult = mock(PlayerResult.class);
		PrayerState prayerState = new PrayerState();
		SequenceGeneratorFactory generatorFactory = mock(SequenceGeneratorFactory.class);
		MechanicsFactory mechanicsFactory = mock(MechanicsFactory.class);
		FieldCoordinate catcherCoordinate = new FieldCoordinate(11, 7);

		when(team.getId()).thenReturn(TEAM_ID);
		when(team.hasPlayer(catcher)).thenReturn(true);
		prayerState.addGetAdditionalCatchesSpp(team);

		FantasyFootballServer server = mock(FantasyFootballServer.class);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getPrayerState()).thenReturn(prayerState);
		when(gameState.getPassState()).thenReturn(new PassState());
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
		when(game.getGameResult()).thenReturn(gameResult);
		when(game.getPassCoordinate()).thenReturn(catcherCoordinate);
		doReturn(thrower).when(game).getThrower();
		doReturn(catcher).when(game).getPlayerById(CATCHER_ID);
		when(actingPlayer.getPlayerId()).thenReturn(THROWER_ID);
		doReturn(thrower).when(actingPlayer).getPlayer();
		when(thrower.getTeam()).thenReturn(team);
		when(catcher.getTeam()).thenReturn(team);
		when(fieldModel.getPlayerCoordinate(thrower)).thenReturn(new FieldCoordinate(10, 7));
		when(fieldModel.getPlayerCoordinate(catcher)).thenReturn(catcherCoordinate);

		PlayerResult throwerResult = mock(PlayerResult.class);
		when(gameResult.getPlayerResult(thrower)).thenReturn(throwerResult);
		when(gameResult.getPlayerResult(catcher)).thenReturn(catcherResult);
		doReturn(catcher).when(catcherResult).getPlayer();

		doReturn(generatorFactory).when(game).getFactory(FactoryType.Factory.SEQUENCE_GENERATOR);
		doReturn(mock(EndPlayerAction.class)).when(generatorFactory)
			.forName(SequenceGenerator.Type.EndPlayerAction.name());
		doReturn(mechanicsFactory).when(game).getFactory(FactoryType.Factory.MECHANIC);
		doReturn(new SppMechanic()).when(mechanicsFactory).forName(Mechanic.Type.SPP.name());
		doReturn(mock(GameMechanic.class)).when(mechanicsFactory).forName(Mechanic.Type.GAME.name());

		utilServerDialog = mockStatic(UtilServerDialog.class);
		utilPlayer = mockStatic(UtilPlayer.class);
		utilPlayer.when(() -> UtilPlayer.hasBall(game, catcher)).thenReturn(true);
		utilPlayer.when(() -> UtilPlayer.findOtherTeam(any(), any())).thenReturn(mock(Team.class));

		step = new StepEndPassing(gameState);
		step.setParameter(new StepParameter(StepParameterKey.CATCHER_ID, CATCHER_ID));
		step.setParameter(new StepParameter(StepParameterKey.END_PLAYER_ACTION, true));
	}

	@AfterEach
	void tearDown() {
		utilServerDialog.close();
		utilPlayer.close();
	}

	@Test
	void caughtPassEarnsAdditionalSpp() {
		when(game.getThrowerAction()).thenReturn(PlayerAction.PASS);

		step.start();

		verify(catcherResult).setCatchesWithAdditionalSpp(1);
	}

	@Test
	void caughtHailMaryPassEarnsAdditionalSpp() {
		when(game.getThrowerAction()).thenReturn(PlayerAction.HAIL_MARY_PASS);

		step.start();

		verify(catcherResult).setCatchesWithAdditionalSpp(1);
	}

	@Test
	void caughtHandOffDoesNotEarnAdditionalSpp() {
		when(game.getThrowerAction()).thenReturn(PlayerAction.HAND_OVER);

		step.start();

		verify(catcherResult, never()).setCatchesWithAdditionalSpp(anyInt());
	}
}
