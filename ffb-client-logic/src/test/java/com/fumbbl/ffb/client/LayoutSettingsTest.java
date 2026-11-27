package com.fumbbl.ffb.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayoutSettingsTest {

	@Test
	void guiScaleDoesNotChangeBasePitchAndWideKeepsItsDugoutMultiplier() {
		LayoutSettings settings = new LayoutSettings(ClientLayout.WIDE, 0.8);
		double pitch = settings.effectivePitchScale();
		assertEquals(1.0, settings.effectiveDugoutScale());
		settings.setGuiScale(0.5);
		assertEquals(0.5, settings.getGuiScale());
		assertEquals(0.625, settings.effectiveDugoutScale());
		assertEquals(pitch, settings.effectivePitchScale());
	}

	@Test
	void restoresValidGuiPercentageAndHandlesInvalidValues() {
		LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, LayoutSettings.parseGuiScale("0.75"));
		assertEquals(0.75, settings.getGuiScale());
		for (String invalid : new String[]{null, "invalid", "NaN", "Infinity"}) {
			settings.setGuiScale(LayoutSettings.parseGuiScale(invalid));
			assertEquals(1.0, settings.getGuiScale());
		}
		settings.setGuiScale(-1.0);
		assertEquals(0.25, settings.getGuiScale());
		settings.setGuiScale(2.0);
		assertEquals(1.0, settings.getGuiScale());
	}
}
