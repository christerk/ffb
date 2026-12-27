package com.fumbbl.ffb.server.step.bb2025.kickoff;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.net.commands.ClientCommandKickoff;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerLogLevel;
import com.fumbbl.ffb.server.factory.SequenceGeneratorFactory;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.SessionManager;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.generator.common.Inducement;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepKickoffTest {

	private static final long GAME_ID = 1L;
	// both coaches see their own team on the left, so the target is always sent as a square of the right half
	private static final FieldCoordinate SENT_TARGET = new FieldCoordinate(20, 7);

	private final Session homeSession = mock(Session.class);
	private final Session awaySession = mock(Session.class);
	private final Map<StepParameterKey, Object> published = new HashMap<>();

	private Game game;
	private DebugLog debugLog;
	private MockedStatic<UtilServerDialog> utilServerDialog;
	private MockedStatic<UtilServerGame> utilServerGame;

	private StepKickoff step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		SessionManager sessionManager = mock(SessionManager.class);
		SequenceGeneratorFactory generatorFactory = mock(SequenceGeneratorFactory.class);
		StepStack stepStack = mock(StepStack.class);
		game = mock(Game.class);
		debugLog = mock(DebugLog.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getId()).thenReturn(GAME_ID);
		when(gameState.getServer()).thenReturn(server);
		when(gameState.getStepStack()).thenReturn(stepStack);
		doAnswer(invocation -> {
			StepParameter parameter = invocation.getArgument(0);
			return published.put(parameter.getKey(), parameter.getValue());
		}).when(stepStack).publishStepParameter(any());
		when(server.getDebugLog()).thenReturn(debugLog);
		when(server.getSessionManager()).thenReturn(sessionManager);
		when(sessionManager.getSessionOfHomeCoach(GAME_ID)).thenReturn(homeSession);
		when(sessionManager.getSessionOfAwayCoach(GAME_ID)).thenReturn(awaySession);
		doReturn(generatorFactory).when(game).getFactory(FactoryType.Factory.SEQUENCE_GENERATOR);
		doReturn(mock(Inducement.class)).when(generatorFactory).forName(anyString());

		utilServerDialog = mockStatic(UtilServerDialog.class);
		utilServerGame = mockStatic(UtilServerGame.class);

		step = new StepKickoff(gameState);
	}

	@AfterEach
	void tearDown() {
		utilServerDialog.close();
		utilServerGame.close();
	}

	@Test
	void homeCoachKicksIntoTheAwayHalf() {
		when(game.isHomePlaying()).thenReturn(true);

		assertAccepted(kickoff(homeSession, SENT_TARGET), SENT_TARGET);
	}

	@Test
	void awayCoachKicksIntoTheHomeHalf() {
		when(game.isHomePlaying()).thenReturn(false);

		assertAccepted(kickoff(awaySession, SENT_TARGET), SENT_TARGET.transform());
	}

	@Test
	void receivingCoachCanNotPlaceTheBall() {
		when(game.isHomePlaying()).thenReturn(true);
		assertIgnored(kickoff(awaySession, SENT_TARGET));

		when(game.isHomePlaying()).thenReturn(false);
		assertIgnored(kickoff(homeSession, SENT_TARGET));
	}

	@Test
	void missingCoordinateIsIgnored() {
		when(game.isHomePlaying()).thenReturn(true);
		assertIgnored(kickoff(homeSession, null));

		when(game.isHomePlaying()).thenReturn(false);
		assertIgnored(kickoff(awaySession, null));
	}

	@Test
	void targetInTheOwnHalfIsIgnored() {
		when(game.isHomePlaying()).thenReturn(true);
		assertIgnored(kickoff(homeSession, new FieldCoordinate(12, 7)));

		when(game.isHomePlaying()).thenReturn(false);
		assertIgnored(kickoff(awaySession, new FieldCoordinate(12, 7)));
	}

	@Test
	void targetOffThePitchIsIgnored() {
		when(game.isHomePlaying()).thenReturn(true);

		assertIgnored(kickoff(homeSession, new FieldCoordinate(26, 7)));
		assertIgnored(kickoff(homeSession, new FieldCoordinate(20, 15)));
		assertIgnored(kickoff(homeSession, new FieldCoordinate(1000, 1000)));
	}

	@Test
	void rejectedCommandIsLogged() {
		when(game.isHomePlaying()).thenReturn(true);

		step.handleCommand(kickoff(awaySession, SENT_TARGET));

		verify(debugLog).log(eq(IServerLogLevel.WARN), eq(GAME_ID), anyString());
	}

	private void assertAccepted(ReceivedCommand command, FieldCoordinate expected) {
		assertEquals(StepCommandStatus.EXECUTE_STEP, step.handleCommand(command));
		assertEquals(expected, published.get(StepParameterKey.KICKOFF_START_COORDINATE));
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	private void assertIgnored(ReceivedCommand command) {
		assertEquals(StepCommandStatus.UNHANDLED_COMMAND, step.handleCommand(command));
		assertTrue(published.isEmpty());
		assertEquals(StepAction.CONTINUE, step.getResult().getNextAction());
	}

	private ReceivedCommand kickoff(Session session, FieldCoordinate coordinate) {
		return new ReceivedCommand(new ClientCommandKickoff(coordinate), session);
	}
}
