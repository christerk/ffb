package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.Direction;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.server.util.UtilServerCatchScatterThrowIn;

/**
 * Rules for the squares involved in a kick-off. All coordinates are seen from the home team.
 */
public class KickoffCoordinateService {

	/**
	 * @return whether the ball may be kicked to the given square, i.e. it is in the half of the receiving team
	 */
	public boolean isLegalTarget(Game game, FieldCoordinate target) {
		FieldCoordinateBounds receivingHalf =
			game.isHomePlaying() ? FieldCoordinateBounds.HALF_AWAY : FieldCoordinateBounds.HALF_HOME;
		return receivingHalf.isInBounds(target);
	}

	/**
	 * Finds the last square on the pitch the ball passes while it scatters. If there is none, because the ball did not
	 * start on the pitch, the square of the pitch closest to the start is returned. The kick is a touchback then, so the
	 * ball is placed again anyway.
	 */
	public FieldCoordinate findLastCoordinateOnPitch(FieldCoordinate start, Direction direction, int distance) {
		for (int remaining = distance; remaining >= 0; remaining--) {
			FieldCoordinate coordinate = UtilServerCatchScatterThrowIn.findScatterCoordinate(start, direction, remaining);
			if (FieldCoordinateBounds.FIELD.isInBounds(coordinate)) {
				return coordinate;
			}
		}
		return new FieldCoordinate(clamp(start.getX(), FieldCoordinate.FIELD_WIDTH),
			clamp(start.getY(), FieldCoordinate.FIELD_HEIGHT));
	}

	private int clamp(int value, int size) {
		return Math.max(0, Math.min(size - 1, value));
	}
}
