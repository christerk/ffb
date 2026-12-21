package com.fumbbl.ffb.server.handler;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.GameStatus;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameCache;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.ServerMode;
import com.fumbbl.ffb.server.db.DbQueryFactory;
import com.fumbbl.ffb.server.db.DbStatementId;
import com.fumbbl.ffb.server.db.query.DbUserSettingsQuery;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.ServerCommunication;
import com.fumbbl.ffb.server.net.SessionManager;
import com.fumbbl.ffb.server.net.commands.InternalServerCommandJoinApproved;
import com.fumbbl.ffb.server.request.ServerRequestProcessor;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServerCommandHandlerJoinApprovedTest {

	private static final long GAME_ID = 1L;
	private static final String HOME_COACH = "homeCoach";
	private static final String AWAY_COACH = "awayCoach";

	private final SessionManager sessionManager = new SessionManager();
	private final Session homeSession = openSession();
	private final Session oldSession = openSession();
	private final Session newSession = openSession();

	private ServerCommunication communication;
	private ServerCommandHandlerJoinApproved handler;

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		GameCache gameCache = mock(GameCache.class);
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		Team homeTeam = mock(Team.class);
		Team awayTeam = mock(Team.class);
		DbQueryFactory queryFactory = mock(DbQueryFactory.class);
		DbUserSettingsQuery settingsQuery = mock(DbUserSettingsQuery.class);
		communication = mock(ServerCommunication.class);

		when(server.getSessionManager()).thenReturn(sessionManager);
		when(server.getCommunication()).thenReturn(communication);
		when(server.getGameCache()).thenReturn(gameCache);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(server.getMode()).thenReturn(ServerMode.FUMBBL);
		when(server.getRequestProcessor()).thenReturn(mock(ServerRequestProcessor.class));
		when(server.getPropertyKeys()).thenReturn(new String[0]);
		when(server.getDbQueryFactory()).thenReturn(queryFactory);
		when(queryFactory.getStatement(DbStatementId.USER_SETTINGS_QUERY)).thenReturn(settingsQuery);
		when(settingsQuery.getSettingNames()).thenReturn(new CommonProperty[0]);
		when(settingsQuery.getSettingValues()).thenReturn(new String[0]);
		when(gameCache.getGameStateById(GAME_ID)).thenReturn(gameState);
		when(gameState.getId()).thenReturn(GAME_ID);
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(gameState.getStatus()).thenReturn(GameStatus.SCHEDULED);
		when(game.getTeamHome()).thenReturn(homeTeam);
		when(game.getTeamAway()).thenReturn(awayTeam);
		when(homeTeam.getId()).thenReturn("home");
		when(homeTeam.getCoach()).thenReturn(HOME_COACH);
		when(awayTeam.getId()).thenReturn("away");
		when(awayTeam.getCoach()).thenReturn(AWAY_COACH);

		handler = new ServerCommandHandlerJoinApproved(server);
	}

	@Test
	void rejoiningAwayCoachReplacesPreviousSessionImmediately() {
		addSession(homeSession, HOME_COACH, ClientMode.PLAYER, true);
		addSession(oldSession, AWAY_COACH, ClientMode.PLAYER, false);

		join(AWAY_COACH, ClientMode.PLAYER);

		assertNull(sessionManager.getCoachForSession(oldSession));
		assertSame(newSession, sessionManager.getSessionOfAwayCoach(GAME_ID));
		assertSame(homeSession, sessionManager.getSessionOfHomeCoach(GAME_ID));
		assertArrayEquals(new Session[]{homeSession}, sessionManager.getSessionsWithoutAwayCoach(GAME_ID));
		verify(communication).close(oldSession);
	}

	@Test
	void rejoiningHomeCoachReplacesPreviousSessionImmediately() {
		addSession(oldSession, HOME_COACH, ClientMode.PLAYER, true);

		join(HOME_COACH, ClientMode.PLAYER);

		assertSame(newSession, sessionManager.getSessionOfHomeCoach(GAME_ID));
		assertEquals(1, sessionManager.getSessionsForGameId(GAME_ID).length);
		verify(communication).close(oldSession);
		verify(communication, never()).sendLeave(any(), any(), any(), any());
	}

	@Test
	void otherClientsAreInformedAboutLeavingBeforeJoining() {
		addSession(homeSession, HOME_COACH, ClientMode.PLAYER, true);
		addSession(oldSession, AWAY_COACH, ClientMode.PLAYER, false);

		join(AWAY_COACH, ClientMode.PLAYER);

		InOrder order = inOrder(communication);
		order.verify(communication).sendLeave(new Session[]{homeSession}, AWAY_COACH, ClientMode.PLAYER,
			Collections.emptyList());
		order.verify(communication).sendJoin(any(), eq(AWAY_COACH), eq(ClientMode.PLAYER), any(), any());
	}

	@Test
	void playerSessionIsKeptForSocketClosedHandlerWhenRejoiningAsSpectator() {
		addSession(homeSession, HOME_COACH, ClientMode.PLAYER, true);
		addSession(oldSession, AWAY_COACH, ClientMode.PLAYER, false);

		join(AWAY_COACH, ClientMode.SPECTATOR);

		// the handler needs the session to pause the game
		assertSame(oldSession, sessionManager.getSessionOfAwayCoach(GAME_ID));
		verify(communication).close(oldSession);
	}

	private void addSession(Session session, String coach, ClientMode mode, boolean homeCoach) {
		sessionManager.addSession(session, GAME_ID, coach, mode, homeCoach, Collections.emptyList());
	}

	private void join(String coach, ClientMode mode) {
		handler.handleCommand(new ReceivedCommand(
			new InternalServerCommandJoinApproved(GAME_ID, null, coach, null, mode, Collections.emptyList()), newSession));
	}

	private Session openSession() {
		Session session = mock(Session.class);
		when(session.isOpen()).thenReturn(true);
		return session;
	}
}
