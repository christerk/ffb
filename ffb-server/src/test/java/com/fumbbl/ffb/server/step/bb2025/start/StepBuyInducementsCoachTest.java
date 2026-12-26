package com.fumbbl.ffb.server.step.bb2025.start;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.PlayerType;
import com.fumbbl.ffb.dialog.DialogBuyPrayersAndInducementsParameter;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameResult;
import com.fumbbl.ffb.model.InducementSet;
import com.fumbbl.ffb.model.Roster;
import com.fumbbl.ffb.model.RosterPosition;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.TeamResult;
import com.fumbbl.ffb.net.commands.ClientCommandBuyInducements;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.UtilGameOption;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.SessionManager;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.util.UtilServerDialog;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

class StepBuyInducementsCoachTest {

	private static final long GAME_ID = 1L;
	private static final String HOME_ID = "home";
	private static final String AWAY_ID = "away";
	private static final int TREASURY = 100000;

	private final Session homeSession = mock(Session.class);
	private final Session awaySession = mock(Session.class);
	private final Session spectatorSession = mock(Session.class);

	private MockedStatic<UtilGameOption> utilGameOption;
	private MockedStatic<UtilServerDialog> utilServerDialog;

	private StepBuyInducements step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		SessionManager sessionManager = mock(SessionManager.class);
		InducementTypeFactory inducementTypeFactory = mock(InducementTypeFactory.class);
		GameResult gameResult = mock(GameResult.class);
		Team homeTeam = team(HOME_ID);
		Team awayTeam = team(AWAY_ID);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getId()).thenReturn(GAME_ID);
		when(gameState.getServer()).thenReturn(server);
		when(server.getSessionManager()).thenReturn(sessionManager);
		when(sessionManager.getSessionOfHomeCoach(GAME_ID)).thenReturn(homeSession);
		when(sessionManager.getSessionOfAwayCoach(GAME_ID)).thenReturn(awaySession);
		when(game.getGameResult()).thenReturn(gameResult);
		when(gameResult.getTeamResultHome()).thenReturn(mock(TeamResult.class));
		when(gameResult.getTeamResultAway()).thenReturn(mock(TeamResult.class));
		when(game.getTeamHome()).thenReturn(homeTeam);
		when(game.getTeamAway()).thenReturn(awayTeam);
		doReturn(inducementTypeFactory).when(game).getFactory(FactoryType.Factory.INDUCEMENT_TYPE);
		when(inducementTypeFactory.allTypes()).thenReturn(Collections.emptyList());

		utilGameOption = mockStatic(UtilGameOption.class);
		utilGameOption.when(() -> UtilGameOption.isOptionEnabled(game, GameOptionId.INDUCEMENTS)).thenReturn(true);
		utilGameOption.when(() -> UtilGameOption.isOptionEnabled(game,
			GameOptionId.INDUCEMENTS_ALLOW_SPENDING_TREASURY_ON_EQUAL_CTV)).thenReturn(true);
		utilServerDialog = mockStatic(UtilServerDialog.class);

		step = new StepBuyInducements(gameState);
		// equal team values, so the home coach is the first to buy
		step.start();
	}

	@AfterEach
	void tearDown() {
		utilGameOption.close();
		utilServerDialog.close();
	}

	@Test
	void acceptsPurchaseFromTheBuyingCoach() {
		assertEquals(StepCommandStatus.EXECUTE_STEP, buy(HOME_ID, homeSession));

		assertDialogShownTo(HOME_ID, AWAY_ID);
		assertPurchases(1);
	}

	@Test
	void ignoresPurchaseForTheOpponent() {
		assertEquals(StepCommandStatus.SKIP_STEP, buy(HOME_ID, awaySession));

		assertNothingBought();
	}

	@Test
	void ignoresPurchaseOfTheCoachNotBuyingYet() {
		assertEquals(StepCommandStatus.SKIP_STEP, buy(AWAY_ID, awaySession));

		assertNothingBought();
	}

	@Test
	void ignoresPurchaseForTheOtherTeamByTheBuyingCoach() {
		assertEquals(StepCommandStatus.SKIP_STEP, buy(AWAY_ID, homeSession));

		assertNothingBought();
	}

	@Test
	void ignoresPurchaseFromSpectator() {
		assertEquals(StepCommandStatus.SKIP_STEP, buy(HOME_ID, spectatorSession));

		assertNothingBought();
	}

	@Test
	void ignoresSecondPurchaseOfTheSameCoach() {
		buy(HOME_ID, homeSession);

		assertEquals(StepCommandStatus.SKIP_STEP, buy(HOME_ID, homeSession));

		assertDialogShownTo(HOME_ID, AWAY_ID);
		assertPurchases(1);
	}

	private StepCommandStatus buy(String teamId, Session session) {
		ClientCommandBuyInducements command = new ClientCommandBuyInducements(teamId, TREASURY, new InducementSet(),
			new String[0], new String[0], null, new String[0]);
		return step.handleCommand(new ReceivedCommand(command, session));
	}

	private void assertNothingBought() {
		assertDialogShownTo(HOME_ID);
		assertPurchases(0);
	}

	private void assertDialogShownTo(String... teamIds) {
		ArgumentCaptor<IDialogParameter> dialogs = ArgumentCaptor.forClass(IDialogParameter.class);
		utilServerDialog.verify(() -> UtilServerDialog.showDialog(any(), dialogs.capture(), anyBoolean()),
			times(teamIds.length));
		assertArrayEquals(teamIds, dialogs.getAllValues().stream()
			.map(dialog -> ((DialogBuyPrayersAndInducementsParameter) dialog).getTeamId()).toArray(String[]::new));
	}

	private void assertPurchases(int amount) {
		assertEquals(amount, IServerJsonOption.INDUCEMENT_COMMANDS.getFrom(null, step.toJsonValue()).size());
	}

	private Team team(String id) {
		Team team = mock(Team.class);
		Roster roster = mock(Roster.class);
		RosterPosition star = mock(RosterPosition.class);
		when(team.getId()).thenReturn(id);
		when(team.getTreasury()).thenReturn(TREASURY);
		when(team.getRoster()).thenReturn(roster);
		when(roster.getPositions()).thenReturn(new RosterPosition[]{star});
		when(star.getType()).thenReturn(PlayerType.STAR);
		when(star.getCost()).thenReturn(TREASURY);
		return team;
	}
}
