package com.fumbbl.ffb.client.layer;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.PassingDistance;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.mechanics.PassMechanic;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * @author Kalimar
 */
public class FieldLayerRangeGrid extends FieldLayer {

	private FieldCoordinate fCenterCoordinate;
	private boolean throwTeamMate;

	public FieldLayerRangeGrid(FantasyFootballClient pClient, PitchDimensionProvider pitchDimensionProvider,
			PitchViewport pitchViewport, FontCache fontCache) {
		super(pClient, pitchDimensionProvider, pitchViewport, fontCache);
	}

	public boolean drawRangeGrid(FieldCoordinate pCenterCoordinate, boolean pThrowTeamMate) {
		if (pCenterCoordinate != null
				&& (!pCenterCoordinate.equals(fCenterCoordinate) || throwTeamMate != pThrowTeamMate)) {
			fCenterCoordinate = pCenterCoordinate;
			throwTeamMate = pThrowTeamMate;
			redrawRangeGrid();
			return true;
		}
		return false;
	}

	private void redrawRangeGrid() {
		clear(true);

		PassMechanic mechanic = (PassMechanic) getClient().getGame()
				.getFactory(FactoryType.Factory.MECHANIC)
				.forName(Mechanic.Type.PASS.name());

		for (int y = 0; y < FieldCoordinate.FIELD_HEIGHT; y++) {
			for (int x = 0; x < FieldCoordinate.FIELD_WIDTH; x++) {
				FieldCoordinate coordinate = new FieldCoordinate(x, y);
				PassingDistance passingDistance = mechanic.findPassingDistance(
						getClient().getGame(), fCenterCoordinate, coordinate, throwTeamMate);

				if (passingDistance != null) {
					markSquare(coordinate, FieldLayerRangeRuler.getColorForPassingDistance(passingDistance));
				}
			}
		}
	}

	public boolean clearRangeGrid() {
		if (fCenterCoordinate != null) {
			fCenterCoordinate = null;
			clear(true);
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void init() {
		if (fCenterCoordinate != null) {
			redrawRangeGrid();
		}
	}

	private void markSquare(FieldCoordinate pCoordinate, Color pColor) {
		if ((pCoordinate != null) && FieldCoordinateBounds.FIELD.isInBounds(pCoordinate)) {
			Graphics2D g2d = getImage().createGraphics();
			g2d.setPaint(pColor);
			fillSquare(g2d, pCoordinate, 1);
			g2d.dispose();
		}
	}
}
