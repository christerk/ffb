package com.fumbbl.ffb.client;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.layout.ClientLayoutManager;
import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.EnumMap;

import static com.fumbbl.ffb.client.layout.ClientLayoutPanel.pixelBounds;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.FIELD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SetupDragHitTesterTest {

	private final PitchViewport pitch;
	private final ReserveBoxViewport reserves;
	private final SetupDragHitTester hitTester;

	SetupDragHitTesterTest() {
		ClientLayout orientation = ClientLayout.LANDSCAPE;
		LayoutSettings settings = new LayoutSettings(orientation, 1.0,
				new EnumMap<>(ClientLayout.class), true, false, false);
		ClientLayoutManager layout = ClientLayoutManager.forSettings(settings);
		layout.resize(layout.defaultContentSize());

		pitch = new PitchViewport(orientation);
		pitch.configure(orientation, layout.pitchScale(), pixelBounds(layout.bounds(FIELD)));
		reserves = new ReserveBoxViewport(new UiDimensionProvider(orientation, layout.runtimeGuiScale()));
		reserves.setViewportBounds(pixelBounds(layout.homeReserveBoxBounds()));
		hitTester = new SetupDragHitTester(pitch, reserves);
	}

	@Test
	void mapsLandscapeReserveHitsFromContentCoordinates() {
		Rectangle bounds = reserves.viewportBounds();
		Dimension slot = reserves.squareSize();
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				hitTester.toFieldCoordinate(bounds.getLocation(), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2),
				hitTester.toFieldCoordinate(new Point(bounds.x + bounds.width - 1, bounds.y), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				hitTester.toFieldCoordinate(new Point(bounds.x, bounds.y + slot.height), 0));
	}

	@Test
	void mapsLandscapePitchHitsFromContentCoordinates() {
		for (FieldCoordinate coordinate : new FieldCoordinate[] {
				new FieldCoordinate(0, 0), new FieldCoordinate(1, 0), new FieldCoordinate(25, 14)
		}) {
			assertEquals(coordinate, hitTester.toFieldCoordinate(pitch.worldToScreen(coordinate, true), 0));
		}
	}

	@Test
	void rejectsPitchBorderInsteadOfReturningOutOfBoundsCoordinates() {
		Rectangle field = pitch.viewportBounds();
		int right = field.x + field.width;
		int bottom = field.y + field.height;
		assertNull(hitTester.toFieldCoordinate(field.getLocation(), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(right - 1, bottom - 1), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(right, field.y + 1), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(field.x + 1, bottom), 0));
	}

	@Test
	void appliesBoxTitleOffsetToReserveHits() {
		Rectangle bounds = reserves.viewportBounds();
		int titleOffset = 10;
		Point point = new Point(bounds.x, bounds.y + reserves.squareSize().height + titleOffset - 1);
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3), hitTester.toFieldCoordinate(point, 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				hitTester.toFieldCoordinate(point, titleOffset));
	}

	@Test
	void returnsNullOutsideReserveAndPitchRegions() {
		Rectangle reserve = reserves.viewportBounds();
		Rectangle field = pitch.viewportBounds();
		assertNull(hitTester.toFieldCoordinate(new Point(reserve.x - 1, reserve.y), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(field.x + field.width + 10, field.y + 10), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(field.x, field.y + field.height + 10), 0));
	}
}
