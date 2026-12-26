package com.fumbbl.ffb.server.handler;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.net.ServerStatus;
import com.fumbbl.ffb.net.commands.ClientCommandJoin;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.ServerMode;
import com.fumbbl.ffb.server.db.DbQueryFactory;
import com.fumbbl.ffb.server.db.DbStatementId;
import com.fumbbl.ffb.server.db.query.DbPasswordForCoachQuery;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.ServerCommunication;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ServerCommandHandlerJoinTest {

	private static final String COACH = "coach";
	private static final String PASSWORD = "secret";

	private final Session session = mock(Session.class);

	private ServerCommunication communication;
	private DbPasswordForCoachQuery passwordQuery;
	private ServerCommandHandlerJoin handler;

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		DbQueryFactory queryFactory = mock(DbQueryFactory.class);
		communication = mock(ServerCommunication.class);
		passwordQuery = mock(DbPasswordForCoachQuery.class);
		when(server.getCommunication()).thenReturn(communication);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(server.getMode()).thenReturn(ServerMode.STANDALONE);
		when(server.getDbQueryFactory()).thenReturn(queryFactory);
		when(queryFactory.getStatement(DbStatementId.PASSWORD_FOR_COACH_QUERY)).thenReturn(passwordQuery);
		when(passwordQuery.execute(COACH)).thenReturn(PASSWORD);
		handler = new ServerCommandHandlerJoin(server);
	}

	@Test
	void joinWithoutClientModeIsIgnored() {
		handler.handleCommand(join(null, PASSWORD));

		verifyNoInteractions(communication);
	}

	@Test
	void missingPasswordIsRejected() {
		handler.handleCommand(join(ClientMode.PLAYER, null));

		assertWrongPassword();
	}

	@Test
	void missingPasswordOfUnknownCoachIsRejected() {
		when(passwordQuery.execute(COACH)).thenReturn(null);

		handler.handleCommand(join(ClientMode.PLAYER, null));

		assertWrongPassword();
	}

	@Test
	void correctPasswordIsApproved() {
		handler.handleCommand(join(ClientMode.PLAYER, PASSWORD));

		verify(communication).handleCommand(any(ReceivedCommand.class));
		verify(communication, never()).sendStatus(any(Session.class), any(), any());
	}

	private void assertWrongPassword() {
		verify(communication).sendStatus(session, ServerStatus.ERROR_WRONG_PASSWORD, null);
		verify(communication, never()).handleCommand(any(ReceivedCommand.class));
	}

	private ReceivedCommand join(ClientMode mode, String password) {
		ClientCommandJoin command = new ClientCommandJoin(mode);
		command.setCoach(COACH);
		command.setPassword(password);
		command.setGameId(1L);
		return new ReceivedCommand(command, session);
	}
}
