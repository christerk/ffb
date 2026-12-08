package com.fumbbl.ffb.client;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.layout.ClientLayoutResult;
import com.fumbbl.ffb.client.layout.LayoutAreas;

import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.Point;
import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SetupDragHitTesterTest {

	@Test
	void mapsLandscapeReserveHitsFromContentCoordinates() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.LANDSCAPE);

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				hitTester.toFieldCoordinate(new Point(0, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 1),
				hitTester.toFieldCoordinate(new Point(48, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2),
				hitTester.toFieldCoordinate(new Point(96, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2),
				hitTester.toFieldCoordinate(new Point(144, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				hitTester.toFieldCoordinate(new Point(0, 48), 0));
	}

	@Test
	void mapsLandscapePitchHitsFromContentCoordinates() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.LANDSCAPE);

		assertNull(hitTester.toFieldCoordinate(new Point(145, 0), 0));
		assertEquals(new FieldCoordinate(0, 0),
				hitTester.toFieldCoordinate(new Point(146, 1), 0));
		assertEquals(new FieldCoordinate(1, 0),
				hitTester.toFieldCoordinate(new Point(176, 1), 0));
		assertEquals(new FieldCoordinate(25, 14),
				hitTester.toFieldCoordinate(new Point(896, 421), 0));
	}

	@Test
	void rejectsPitchBorderInsteadOfReturningOutOfBoundsCoordinates() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.LANDSCAPE);

		assertNull(hitTester.toFieldCoordinate(new Point(926, 451), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(927, 1), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(146, 452), 0));
	}

	@Test
	void mapsPortraitReserveHitsFromContentCoordinates() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.PORTRAIT);

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
				hitTester.toFieldCoordinate(new Point(0, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 1),
				hitTester.toFieldCoordinate(new Point(55, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2),
				hitTester.toFieldCoordinate(new Point(110, 0), 0));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				hitTester.toFieldCoordinate(new Point(0, 55), 0));
	}

	@Test
	void mapsPortraitPitchHitsUsingTheSameViewportAsNormalInput() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.PORTRAIT);

		assertEquals(new FieldCoordinate(25, 0), hitTester.toFieldCoordinate(new Point(166, 1), 0));
		assertEquals(new FieldCoordinate(15, 0), hitTester.toFieldCoordinate(new Point(166, 330), 0));
		assertEquals(new FieldCoordinate(14, 0),
				hitTester.toFieldCoordinate(new Point(166, 331), 0));
		assertEquals(new FieldCoordinate(11, 14),
				hitTester.toFieldCoordinate(new Point(586, 421), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(165, 782), 0));
	}

	@Test
	void appliesBoxTitleOffsetToReserveHits() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.LANDSCAPE);

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 3),
				hitTester.toFieldCoordinate(new Point(0, 58), 10));
	}

	@Test
	void returnsNullOutsideReserveAndPitchRegions() {
		SetupDragHitTester hitTester = hitTester(ClientLayout.LANDSCAPE);

		assertNull(hitTester.toFieldCoordinate(new Point(-1, 0), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(1000, 0), 0));
		assertNull(hitTester.toFieldCoordinate(new Point(145, 712), 0));
	}

	private SetupDragHitTester hitTester(ClientLayout layout) {
		LayoutSettings layoutSettings = new LayoutSettings(layout, 1.0,
				new EnumMap<>(ClientLayout.class), false, false, false);
		UiDimensionProvider uiDimensionProvider = new UiDimensionProvider(layout, layoutSettings.getGuiScale());
		PitchViewport pitchViewport = new PitchViewport(layout);

		ClientLayoutResult layoutResult = LayoutAreas.forSettings(layoutSettings)
				.calculate(defaultLayoutSize(layout));

		pitchViewport.configure(layout, layoutResult.pitchScale(), layoutResult.fieldBounds());

		ReserveBoxViewport reserveBoxViewport = new ReserveBoxViewport(uiDimensionProvider);
		reserveBoxViewport.setViewportBounds(layoutResult.homeReserveBoxBounds());

		return new SetupDragHitTester(pitchViewport, reserveBoxViewport);
	}

	private Dimension defaultLayoutSize(ClientLayout layout) {
		switch (layout) {
			case PORTRAIT:
				return new Dimension(782, 969);
			case SQUARE:
				return new Dimension(1044, 784);
			case WIDE:
				return new Dimension(1776, 1030);
			default:
				return new Dimension(1072, 712);
		}
	}
}
