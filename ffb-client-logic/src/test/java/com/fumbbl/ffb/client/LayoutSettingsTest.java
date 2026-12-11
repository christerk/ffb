package com.fumbbl.ffb.client;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutSettingsTest {

	@Test
	void restoresValidGuiPercentageAndHandlesInvalidValues() {
		LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, LayoutSettings.parseGuiScale("0.75"),
				new EnumMap<>(ClientLayout.class), false, false, false);
		assertEquals(0.75, settings.getGuiScale());
		for (String invalid : new String[]{null, "invalid", "NaN", "Infinity"}) {
			LayoutSettings updated = settings.withLayoutAndGuiScale(ClientLayout.LANDSCAPE,
					LayoutSettings.parseGuiScale(invalid));
			assertEquals(1.0, updated.getGuiScale());
		}
		assertEquals(0.25, settings.withLayoutAndGuiScale(ClientLayout.LANDSCAPE, -1.0).getGuiScale());
		assertEquals(1.0, settings.withLayoutAndGuiScale(ClientLayout.LANDSCAPE, 2.0).getGuiScale());
	}

	@Test
	void creatingUpdatedSettingsLeavesTheOriginalSettingsIntact() {
		EnumMap<ClientLayout, Double> dividerOffsets = new EnumMap<>(ClientLayout.class);
		dividerOffsets.put(ClientLayout.LANDSCAPE, 20.0);
		LayoutSettings original = new LayoutSettings(ClientLayout.LANDSCAPE, 0.8, dividerOffsets, true, true, true);

		dividerOffsets.put(ClientLayout.LANDSCAPE, 30.0);
		LayoutSettings updated = original.withLayoutAndGuiScale(ClientLayout.PORTRAIT, 0.5);

		assertEquals(ClientLayout.LANDSCAPE, original.getLayout());
		assertEquals(0.8, original.getGuiScale());
		assertEquals(20.0, original.getDividerOffset());
		assertEquals(ClientLayout.PORTRAIT, updated.getLayout());
		assertEquals(0.5, updated.getGuiScale());
		assertTrue(updated.isPreservePitchSize());
		assertTrue(updated.isFlexiblePortraitResize());
		assertTrue(updated.isFlexibleSquareResize());
	}

	@Test
	void dividerPreferencesStayIndependentAcrossLayoutAndGuiScaleChanges() {
		LayoutSettings landscape = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0,
				new EnumMap<>(ClientLayout.class), false, false, false);
		landscape.setDividerOffset(20.0);

		LayoutSettings wide = landscape.withLayoutAndGuiScale(ClientLayout.WIDE, 0.75);
		assertEquals(0.0, wide.getDividerOffset());
		wide.setDividerOffset(-15.0);

		LayoutSettings restoredLandscape = wide.withLayoutAndGuiScale(ClientLayout.LANDSCAPE, 0.5);
		assertEquals(20.0, restoredLandscape.getDividerOffset());
		restoredLandscape.setDividerOffset(0.0);

		assertEquals(0.0, restoredLandscape.getDividerOffset());
		assertEquals(20.0, landscape.getDividerOffset());
		assertEquals(-15.0, restoredLandscape.withLayoutAndGuiScale(ClientLayout.WIDE, 1.0).getDividerOffset());
	}
}
