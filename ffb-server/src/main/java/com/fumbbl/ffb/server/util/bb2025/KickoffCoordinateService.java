package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.model.Game;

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
}
