package com.fumbbl.ffb.client;

import com.fumbbl.ffb.FieldCoordinate;
import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BoxViewportTest {

	@Test
	void mapsLandscapeContentPointToHomeReserveCoordinate() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				viewport.screenToReserve(new Point(0, 0)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 1),
				viewport.screenToReserve(new Point(48, 0)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2),
				viewport.screenToReserve(new Point(96, 0)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				viewport.screenToReserve(new Point(0, 48)));
	}

	@Test
	void mapsVisibleSlotEdgesAcrossLayoutsAndGuiScales() {
		for (ClientLayout layout : ClientLayout.values()) {
			for (double scale : new double[] { 0.125, 0.5, 0.73, 0.9, 1.0, 1.37, 2.0 }) {
				UiDimensionProvider dimensions = new UiDimensionProvider(layout, scale);
				Dimension box = dimensions.dimension(Component.BOX);
				BoxViewport viewport = new BoxViewport();
				viewport.configure(layout, scale, 2);
				viewport.setViewportBounds(new Rectangle(10, 20, box.width, box.height));

				for (int slot = 0; slot < 9; slot++) {
					Rectangle bounds = viewport.pixelBounds(viewport.localSquare(slot, 0));
					FieldCoordinate expected = new FieldCoordinate(FieldCoordinate.RSV_HOME_X, slot);
					String description = layout + " scale " + scale + " slot " + slot;

					int right = Math.min(bounds.x + bounds.width, box.width) - 1;

					assertEquals(expected, viewport.screenToReserve(
							new Point(10 + bounds.x, 20 + bounds.y)), description);
					assertEquals(expected, viewport.screenToReserve(
							new Point(10 + right, 20 + bounds.y + bounds.height - 1)), description);
				}
			}
		}
	}

	@Test
	void appliesViewportOffsetBeforeMapping() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);
		viewport.setViewportBounds(new Rectangle(10, 20, 145, 430));

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				viewport.screenToReserve(new Point(10, 20)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				viewport.screenToReserve(new Point(10, 68)));
	}

	@Test
	void excludesTitleFromReserveGrid() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);
		viewport.configure(ClientLayout.LANDSCAPE, 1.0, 10);

		assertNull(viewport.screenToReserve(new Point(0, 9)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				viewport.screenToReserve(new Point(0, 10)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				viewport.screenToReserve(new Point(0, 58)));
	}

	@Test
	void rejectsPointsOutsideViewportBounds() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);

		assertNull(viewport.screenToReserve(new Point(-1, 0)));
		assertNull(viewport.screenToReserve(new Point(0, -1)));
		assertNull(viewport.screenToReserve(new Point(145, 0)));
		assertNull(viewport.screenToReserve(new Point(0, 430)));
	}

	@Test
	void mapsPortraitContentPointUsingPortraitBoxSquareSize() {
		BoxViewport viewport = viewport(ClientLayout.PORTRAIT);

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				viewport.screenToReserve(new Point(0, 0)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 1),
				viewport.screenToReserve(new Point(55, 0)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				viewport.screenToReserve(new Point(0, 55)));
	}

	@Test
	void setViewportBoundsUsesDefensiveCopy() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);
		Rectangle bounds = new Rectangle(10, 20, 145, 430);

		viewport.setViewportBounds(bounds);
		bounds.x = 99;

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				viewport.screenToReserve(new Point(10, 20)));
	}

	@Test
	void excludesUnusedRightMargin() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2),
				viewport.screenToReserve(new Point(143, 0)));
		assertNull(viewport.screenToReserve(new Point(144, 0)));
	}

	@Test
	void usesCurrentTitleHeightAfterScalingDown() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);
		viewport.configure(ClientLayout.LANDSCAPE, 1.0, 20);
		viewport.configure(ClientLayout.LANDSCAPE, 0.5, 10);

		assertNull(viewport.screenToReserve(new Point(0, 9)));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				viewport.screenToReserve(new Point(0, 34)));
	}

	@Test
	void preservesFractionalSlotGeometry() {
		BoxViewport viewport = viewport(ClientLayout.PORTRAIT);
		viewport.configure(ClientLayout.PORTRAIT, 0.9, 10);

		assertEquals(49.5, viewport.localSquare(1, 0).getX());
		assertEquals(59.5, viewport.localSquare(3, 0).getY());
		assertEquals(406.0, viewport.localSquare(24, 0).getY());
	}

	@Test
	void calculatesSectionHeightIncludingEmptyAndPartialRows() {
		BoxViewport viewport = viewport(ClientLayout.LANDSCAPE);
		viewport.configure(ClientLayout.LANDSCAPE, 1.0, 10);

		assertEquals(10.0, viewport.sectionHeight(0));
		assertEquals(58.0, viewport.sectionHeight(1));
		assertEquals(58.0, viewport.sectionHeight(3));
		assertEquals(106.0, viewport.sectionHeight(4));
	}

	private BoxViewport viewport(ClientLayout layout) {
		BoxViewport viewport = new BoxViewport();
		viewport.configure(layout, 1.0, 0);
		viewport.setViewportBounds(new Rectangle(Component.BOX.dimension(layout)));
		return viewport;
	}
}