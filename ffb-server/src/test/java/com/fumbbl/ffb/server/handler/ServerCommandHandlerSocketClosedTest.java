package com.fumbbl.ffb.server.handler;

import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.ReplayCache;
import com.fumbbl.ffb.server.ReplayState;
import com.fumbbl.ffb.server.ServerSketchManager;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.ReplaySessionManager;
import com.fumbbl.ffb.server.net.ServerCommunication;
import com.fumbbl.ffb.server.net.commands.InternalServerCommandSocketClosed;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ServerCommandHandlerSocketClosedTest {

	private static final String REPLAY = "replay";

	@Test
	void replaySessionIsUnregisteredEvenIfInformingOthersFails() {
		Session closing = mock(Session.class);
		Session other = mock(Session.class);
		ReplaySessionManager sessionManager = new ReplaySessionManager();
		sessionManager.addSession(closing, REPLAY, "closing");
		sessionManager.addSession(other, REPLAY, "other");
		ReplayCache replayCache = mock(ReplayCache.class);
		when(replayCache.replayState(REPLAY)).thenReturn(new ReplayState(REPLAY));
		ServerCommunication communication = mock(ServerCommunication.class);
		doThrow(new IllegalStateException("broken")).when(communication).sendToReplaySession(any(), any());
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		when(server.getReplaySessionManager()).thenReturn(sessionManager);
		when(server.getReplayCache()).thenReturn(replayCache);
		when(server.getSketchManager()).thenReturn(new ServerSketchManager());
		when(server.getCommunication()).thenReturn(communication);

		assertThrows(IllegalStateException.class, () -> new ServerCommandHandlerSocketClosed(server)
			.handleCommand(new ReceivedCommand(new InternalServerCommandSocketClosed(), closing)));

		assertFalse(sessionManager.has(closing));
		assertTrue(sessionManager.has(other));
	}
}
