package com.fumbbl.ffb.server.util;

import com.fumbbl.ffb.Direction;
import com.fumbbl.ffb.FieldCoordinate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KickoffScatterServiceTest {

	private final KickoffScatterService service = new KickoffScatterService();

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
}
