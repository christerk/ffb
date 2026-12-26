package com.fumbbl.ffb.server.handler;

import com.fumbbl.ffb.net.commands.ClientCommandJoinReplay;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.ReplayCache;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.ReplaySessionManager;
import com.fumbbl.ffb.server.net.ServerCommunication;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ServerCommandHandlerJoinReplayTest {

	private final Session session = mock(Session.class);
	private final ReplaySessionManager sessionManager = new ReplaySessionManager();

	private ServerCommunication communication;
	private ServerCommandHandlerJoinReplay handler;

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		communication = mock(ServerCommunication.class);
		when(server.getCommunication()).thenReturn(communication);
		when(server.getReplaySessionManager()).thenReturn(sessionManager);
		when(server.getReplayCache()).thenReturn(mock(ReplayCache.class));
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		handler = new ServerCommandHandlerJoinReplay(server);
	}

	@Test
	void joinWithoutReplayNameIsIgnored() {
		handler.handleCommand(join(null));

		assertFalse(sessionManager.has(session));
		verifyNoInteractions(communication);
	}

	@Test
	void joinWithReplayNameIsAccepted() {
		handler.handleCommand(join("replay"));

		assertTrue(sessionManager.has(session));
	}

	private ReceivedCommand join(String replayName) {
		ClientCommandJoinReplay command = mock(ClientCommandJoinReplay.class);
		when(command.getReplayName()).thenReturn(replayName);
		when(command.getCoach()).thenReturn("coach");
		return new ReceivedCommand(command, session);
	}
}
