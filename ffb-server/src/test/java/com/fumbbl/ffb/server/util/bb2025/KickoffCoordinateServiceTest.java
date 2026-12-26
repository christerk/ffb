package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.Direction;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.model.Game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KickoffCoordinateServiceTest {

	private final KickoffCoordinateService service = new KickoffCoordinateService();

	@Test
	void homeTeamKicksIntoTheAwayHalf() {
		Game game = game(true);

		assertTrue(service.isLegalTarget(game, new FieldCoordinate(13, 0)));
		assertTrue(service.isLegalTarget(game, new FieldCoordinate(25, 14)));
		assertFalse(service.isLegalTarget(game, new FieldCoordinate(12, 7)));
	}

	@Test
	void awayTeamKicksIntoTheHomeHalf() {
		Game game = game(false);

		assertTrue(service.isLegalTarget(game, new FieldCoordinate(0, 0)));
		assertTrue(service.isLegalTarget(game, new FieldCoordinate(12, 14)));
		assertFalse(service.isLegalTarget(game, new FieldCoordinate(13, 7)));
	}

	@Test
	void missingAndOffPitchTargetsAreIllegal() {
		Game game = game(true);

		assertFalse(service.isLegalTarget(game, null));
		assertFalse(service.isLegalTarget(game, new FieldCoordinate(26, 7)));
		assertFalse(service.isLegalTarget(game, new FieldCoordinate(FieldCoordinate.RSV_AWAY_X, 7)));
		assertFalse(service.isLegalTarget(game, new FieldCoordinate(20, -1)));
	}

	@Test
	void ballLandingOnThePitchKeepsItsSquare() {
		assertEquals(new FieldCoordinate(20, 4),
			service.findLastCoordinateOnPitch(new FieldCoordinate(20, 7), Direction.NORTH, 3));
	}

	@Test
	void ballLeavingThePitchStopsAtTheLastSquare() {
		assertEquals(new FieldCoordinate(25, 5),
			service.findLastCoordinateOnPitch(new FieldCoordinate(23, 7), Direction.NORTHEAST, 6));
		assertEquals(new FieldCoordinate(25, 7),
			service.findLastCoordinateOnPitch(new FieldCoordinate(25, 7), Direction.EAST, 6));
	}

	@Test
	void startOffThePitchFallsBackToTheClosestSquare() {
		assertEquals(new FieldCoordinate(25, 14),
			service.findLastCoordinateOnPitch(new FieldCoordinate(100, 100), Direction.EAST, 6));
		assertEquals(new FieldCoordinate(0, 0),
			service.findLastCoordinateOnPitch(new FieldCoordinate(-100, -100), Direction.WEST, 6));
	}

	private Game game(boolean homePlaying) {
		Game game = mock(Game.class);
		when(game.isHomePlaying()).thenReturn(homePlaying);
		return game;
	}
}
