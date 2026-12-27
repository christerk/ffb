package com.fumbbl.ffb.server.net;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.net.NetCommand;
import com.fumbbl.ffb.net.commands.ClientCommandTalk;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameCache;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.ReplayCache;
import com.fumbbl.ffb.server.ReplayState;
import com.fumbbl.ffb.server.handler.ServerCommandHandlerFactory;
import com.fumbbl.ffb.server.net.commands.InternalServerCommandSocketClosed;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServerCommunicationTest {

	private static final long GAME_ID = 1L;
	private static final String REPLAY = "replay";

	private final SessionManager sessionManager = new SessionManager();
	private final ReplaySessionManager replaySessionManager = new ReplaySessionManager();
	private final Session homeSession = openSession();
	private final Session awaySession = openSession();
	private final Session spectatorSession = openSession();
	private final RuntimeException failure = new IllegalStateException("broken handler");

	private DebugLog debugLog;
	private GameState gameState;
	private ServerCommandHandlerFactory handlerFactory;
	private ServerCommunication communication;

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		GameCache gameCache = mock(GameCache.class);
		ReplayCache replayCache = mock(ReplayCache.class);
		debugLog = mock(DebugLog.class);
		gameState = mock(GameState.class);
		handlerFactory = mock(ServerCommandHandlerFactory.class);
		communication = new ServerCommunication(server);

		when(server.getSessionManager()).thenReturn(sessionManager);
		when(server.getReplaySessionManager()).thenReturn(replaySessionManager);
		when(server.getGameCache()).thenReturn(gameCache);
		when(server.getReplayCache()).thenReturn(replayCache);
		when(server.getDebugLog()).thenReturn(debugLog);
		when(server.getCommandHandlerFactory()).thenReturn(handlerFactory);
		when(server.getCommunication()).thenReturn(communication);
		when(gameCache.getGameStateById(GAME_ID)).thenReturn(gameState);
		when(gameState.getId()).thenReturn(GAME_ID);
		when(replayCache.replayState(REPLAY)).thenReturn(new ReplayState(REPLAY));

		sessionManager.addSession(homeSession, GAME_ID, "home", ClientMode.PLAYER, true, Collections.emptyList());
		sessionManager.addSession(awaySession, GAME_ID, "away", ClientMode.PLAYER, false, Collections.emptyList());
		sessionManager.addSession(spectatorSession, GAME_ID, "spectator", ClientMode.SPECTATOR, false,
			Collections.emptyList());
	}

	@Test
	void failingSpectatorCommandClosesOnlyTheSpectator() {
		givenFailingHandler();

		process(clientCommand(), spectatorSession);

		verify(spectatorSession).close();
		verify(homeSession, never()).close();
		verify(awaySession, never()).close();
		verify(debugLog).log(GAME_ID, failure);
	}

	@Test
	void failingCoachCommandClosesOnlyTheCoachAndDoesNotReachTheGame() {
		givenFailingHandler();

		process(clientCommand(), homeSession);

		verify(homeSession).close();
		verify(awaySession, never()).close();
		verify(spectatorSession, never()).close();
		verify(gameState, never()).handleCommand(any(ReceivedCommand.class));
	}

	@Test
	void failingReplayCommandClosesOnlyTheSender() {
		Session sender = openSession();
		Session other = openSession();
		replaySessionManager.addSession(other, REPLAY, "other");
		replaySessionManager.addSession(sender, REPLAY, "sender");
		givenFailingHandler();

		process(clientCommand(), sender);

		verify(sender).close();
		verify(other, never()).close();
		verify(debugLog).logReplay(eq(REPLAY), any(Throwable.class));
	}

	@Test
	void commandThatCanNotBeLoggedClosesOnlyTheSender() {
		doThrow(failure).when(debugLog).logClientCommand(anyInt(), any());

		process(clientCommand(), spectatorSession);

		verify(spectatorSession).close();
		verify(homeSession, never()).close();
	}

	@Test
	void queuedCommandsOfTheDisconnectedCoachDoNotReachTheGame() {
		givenClosedSocketHandler();
		ReceivedCommand failing = new ReceivedCommand(clientCommand(), homeSession);
		doThrow(failure).when(handlerFactory).handleCommand(failing);

		communication.handleCommand(failing);
		process(clientCommand(), homeSession);

		verify(gameState, never()).handleCommand(any(ReceivedCommand.class));
		assertNull(sessionManager.getSessionOfHomeCoach(GAME_ID));
	}

	@Test
	void failureWhileClosingTheSenderIsContained() {
		givenFailingHandler();
		doThrow(new IllegalStateException("already closed")).when(spectatorSession).close();

		process(clientCommand(), spectatorSession);

		verify(homeSession, never()).close();
	}

	@Test
	void failingInternalCommandStillShutsDownTheGame() {
		givenFailingHandler();

		process(new InternalServerCommandSocketClosed(), homeSession);

		verify(homeSession).close();
		verify(awaySession).close();
		verify(spectatorSession).close();
	}

	@Test
	void failingStepShutsDownTheGameAndUnregistersAllSessions() {
		givenClosedSocketHandler();
		doThrow(failure).when(gameState).handleCommand(any(ReceivedCommand.class));

		process(clientCommand(), homeSession);

		verify(homeSession).close();
		verify(awaySession).close();
		verify(spectatorSession).close();
		assertEquals(0, sessionManager.getSessionsForGameId(GAME_ID).length);
		verify(debugLog).log(GAME_ID, failure);
	}

	@Test
	void sessionThatCanNotBeClosedDoesNotKeepOthersConnected() {
		doThrow(failure).when(gameState).handleCommand(any(ReceivedCommand.class));
		doThrow(new IllegalStateException("already closed")).when(homeSession).close();
		doThrow(new IllegalStateException("already closed")).when(awaySession).close();

		process(clientCommand(), homeSession);

		verify(homeSession).close();
		verify(awaySession).close();
		verify(spectatorSession).close();
	}

	@Test
	void failingInternalReplayCommandShutsDownTheReplay() {
		Session first = openSession();
		Session second = openSession();
		replaySessionManager.addSession(first, REPLAY, "first");
		replaySessionManager.addSession(second, REPLAY, "second");
		givenFailingHandler();

		process(new InternalServerCommandSocketClosed(), first);

		verify(first).close();
		verify(second).close();
		verify(homeSession, never()).close();
	}

	@Test
	void workingCoachCommandReachesTheGame() {
		process(clientCommand(), homeSession);

		verify(gameState).handleCommand(any(ReceivedCommand.class));
		verify(homeSession, never()).close();
		verify(debugLog, never()).log(anyLong(), any(Throwable.class));
		verify(debugLog, never()).logReplay(anyString(), any(Throwable.class));
	}

	private void givenFailingHandler() {
		doThrow(failure).when(handlerFactory).handleCommand(any());
	}

	private void givenClosedSocketHandler() {
		doAnswer(invocation -> {
			ReceivedCommand command = invocation.getArgument(0);
			if (command.getCommand() instanceof InternalServerCommandSocketClosed) {
				sessionManager.removeSession(command.getSession());
			}
			return null;
		}).when(handlerFactory).handleCommand(any());
	}

	/**
	 * The shutdown handles all queued commands in the calling thread.
	 */
	private void process(NetCommand command, Session session) {
		communication.handleCommand(new ReceivedCommand(command, session));
		communication.shutdown();
	}

	private NetCommand clientCommand() {
		return new ClientCommandTalk("hello");
	}

	private Session openSession() {
		Session session = mock(Session.class);
		when(session.isOpen()).thenReturn(true);
		return session;
	}
}
