package com.fumbbl.ffb.server.step;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.factory.DirectionFactory;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.bb2025.kickoff.StepKickoffScatterRoll;
import com.fumbbl.ffb.server.step.bb2025.kickoff.StepKickoffScatterRollAskAfter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The scatter steps run on the single command thread of the server, so they have to end for every start coordinate.
 */
class KickoffScatterOffPitchTest {

	private static final int ROLL_EAST = 3;

	private final Map<StepParameterKey, Object> published = new HashMap<>();

	private GameState gameState;
	private FieldModel fieldModel;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		fieldModel = mock(FieldModel.class);
		Game game = mock(Game.class);
		Team team = mock(Team.class);
		DiceRoller diceRoller = mock(DiceRoller.class);
		StepStack stepStack = mock(StepStack.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getDiceRoller()).thenReturn(diceRoller);
		when(gameState.getStepStack()).thenReturn(stepStack);
		doAnswer(invocation -> {
			StepParameter parameter = invocation.getArgument(0);
			return published.put(parameter.getKey(), parameter.getValue());
		}).when(stepStack).publishStepParameter(any());
		when(diceRoller.rollScatterDirection()).thenReturn(ROLL_EAST);
		when(diceRoller.rollScatterDistance()).thenReturn(3);
		doReturn(new DirectionFactory()).when(game).getFactory(FactoryType.Factory.DIRECTION);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.isHomePlaying()).thenReturn(true);
		// no master chef rolls in BB2020
		when(game.getHalf()).thenReturn(3);
		when(game.getTeamHome()).thenReturn(team);
		when(team.getPlayers()).thenReturn(new Player[0]);
	}

	@Test
	void scatterRollEndsForStartOffThePitch() {
		assertTouchback(new StepKickoffScatterRoll(gameState));
	}

	@Test
	void scatterRollAskAfterEndsForStartOffThePitch() {
		assertTouchback(new StepKickoffScatterRollAskAfter(gameState));
	}

	@Test
	void scatterRollStopsAtTheLastSquareOnThePitch() {
		assertStopsAtTheEdge(new StepKickoffScatterRoll(gameState));
	}

	@Test
	void scatterRollAskAfterStopsAtTheLastSquareOnThePitch() {
		assertStopsAtTheEdge(new StepKickoffScatterRollAskAfter(gameState));
	}

	@Test
	void scatterRollEndsForStartOffThePitchInBb2016() {
		assertTouchback(new com.fumbbl.ffb.server.step.bb2016.StepKickoffScatterRoll(gameState));
	}

	@Test
	void scatterRollEndsForStartOffThePitchInBb2020() {
		assertTouchback(new com.fumbbl.ffb.server.step.bb2020.StepKickoffScatterRoll(gameState));
	}

	@Test
	void scatterRollStopsAtTheLastSquareOnThePitchInBb2016() {
		assertStopsAtTheEdge(new com.fumbbl.ffb.server.step.bb2016.StepKickoffScatterRoll(gameState));
	}

	@Test
	void scatterRollStopsAtTheLastSquareOnThePitchInBb2020() {
		assertStopsAtTheEdge(new com.fumbbl.ffb.server.step.bb2020.StepKickoffScatterRoll(gameState));
	}

	private void assertTouchback(AbstractStep step) {
		run(step, new FieldCoordinate(100, 100));

		assertEquals(true, published.get(StepParameterKey.TOUCHBACK));
		assertTrue(FieldCoordinateBounds.FIELD.isInBounds(ballCoordinate()));
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	private void assertStopsAtTheEdge(AbstractStep step) {
		run(step, new FieldCoordinate(24, 7));

		assertEquals(true, published.get(StepParameterKey.TOUCHBACK));
		assertEquals(new FieldCoordinate(25, 7), ballCoordinate());
	}

	private void run(AbstractStep step, FieldCoordinate start) {
		step.setParameter(new StepParameter(StepParameterKey.KICKOFF_START_COORDINATE, start));
		assertTimeoutPreemptively(Duration.ofSeconds(5), step::start);
	}

	private FieldCoordinate ballCoordinate() {
		ArgumentCaptor<FieldCoordinate> captor = ArgumentCaptor.forClass(FieldCoordinate.class);
		verify(fieldModel).setBallCoordinate(captor.capture());
		return captor.getValue();
	}
}
