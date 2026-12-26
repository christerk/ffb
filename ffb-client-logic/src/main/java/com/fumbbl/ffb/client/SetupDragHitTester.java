package com.fumbbl.ffb.client;

import com.fumbbl.ffb.FieldCoordinate;

import java.awt.Point;

/**
 * Converts setup drag points in client-content coordinates to FieldCoordinate
 * values.
 *
 * This class chooses between pitch and reserve-box hit testing while keeping
 * drag state, selected player handling, and setup commands outside the mapper.
 */

public class SetupDragHitTester {

	private final PitchViewport pitchViewport;
	private final BoxViewport boxViewport;

	public SetupDragHitTester(PitchViewport pitchViewport, BoxViewport boxViewport) {
		this.pitchViewport = pitchViewport;
		this.boxViewport = boxViewport;
	}

	public FieldCoordinate toFieldCoordinate(Point contentPoint) {
		FieldCoordinate reserveCoordinate = boxViewport.screenToReserve(contentPoint);
		if (reserveCoordinate != null) {
			return reserveCoordinate;
		}

		return pitchViewport.screenToWorld(contentPoint);
	}
}
