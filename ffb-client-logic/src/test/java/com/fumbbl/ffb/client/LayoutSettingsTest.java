package com.fumbbl.ffb.client;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutSettingsTest {

	@Test
	void guiScaleDoesNotChangeBasePitchAndWideKeepsItsDugoutMultiplier() {
		LayoutSettings settings = new LayoutSettings(ClientLayout.WIDE, 0.8,
				new EnumMap<>(ClientLayout.class), false, false, false);
		double pitch = settings.effectivePitchScale();
		assertEquals(1.0, settings.effectiveDugoutScale());
		LayoutSettings updated = settings.withLayoutAndGuiScale(ClientLayout.WIDE, 0.5);
		assertEquals(0.5, updated.getGuiScale());
		assertEquals(0.625, updated.effectiveDugoutScale());
		assertEquals(pitch, updated.effectivePitchScale());
	}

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
		EnumMap<ClientLayout, Double> dividerScales = new EnumMap<>(ClientLayout.class);
		dividerScales.put(ClientLayout.LANDSCAPE, 1.1);
		LayoutSettings original = new LayoutSettings(ClientLayout.LANDSCAPE, 0.8, dividerScales, true, true, true);

		dividerScales.put(ClientLayout.LANDSCAPE, 1.2);
		LayoutSettings updatedDivider = original.withDividerScale(1.3);
		LayoutSettings updatedLayout = updatedDivider.withLayoutAndGuiScale(ClientLayout.PORTRAIT, 0.5);

		assertEquals(ClientLayout.LANDSCAPE, original.getLayout());
		assertEquals(0.8, original.getGuiScale());
		assertEquals(Double.valueOf(1.1), original.getDividerScale());
		assertEquals(ClientLayout.LANDSCAPE, updatedDivider.getLayout());
		assertEquals(0.8, updatedDivider.getGuiScale());
		assertEquals(Double.valueOf(1.3), updatedDivider.getDividerScale());
		assertEquals(ClientLayout.PORTRAIT, updatedLayout.getLayout());
		assertEquals(0.5, updatedLayout.getGuiScale());
		assertTrue(updatedLayout.isPreservePitchSize());
		assertTrue(updatedLayout.isFlexiblePortraitResize());
		assertTrue(updatedLayout.isFlexibleSquareResize());
	}

	@Test
	void dividerPreferencesStayIndependentAcrossLayoutAndGuiScaleChanges() {
		LayoutSettings landscape = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0,
				new EnumMap<>(ClientLayout.class), false, false, false).withDividerScale(1.1);
		LayoutSettings wide = landscape.withLayoutAndGuiScale(ClientLayout.WIDE, 0.75);
		assertNull(wide.getDividerScale());

		LayoutSettings wideWithDivider = wide.withDividerScale(0.9);
		LayoutSettings restoredLandscape = wideWithDivider.withLayoutAndGuiScale(ClientLayout.LANDSCAPE, 0.5);
		assertEquals(Double.valueOf(1.1), restoredLandscape.getDividerScale());
		assertEquals(Double.valueOf(0.9), restoredLandscape.withLayoutAndGuiScale(ClientLayout.WIDE, 1.0)
				.getDividerScale());

		LayoutSettings clearedLandscape = restoredLandscape.withDividerScale(null);
		assertNull(clearedLandscape.getDividerScale());
		assertEquals(Double.valueOf(1.1), restoredLandscape.getDividerScale());
		assertEquals(Double.valueOf(0.9), clearedLandscape.withLayoutAndGuiScale(ClientLayout.WIDE, 1.0)
				.getDividerScale());
	}
}
