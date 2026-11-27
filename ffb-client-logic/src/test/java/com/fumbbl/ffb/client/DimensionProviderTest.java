package com.fumbbl.ffb.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class DimensionProviderTest {

	@Test
	void uiProviderUsesGuiScale() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.WIDE, 0.8);

		assertEquals(0.8, new UiDimensionProvider(layoutSettings).effectiveScale(), 0.0001);
	}

	@Test
	void uiProviderUsesRuntimeGuiScale() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.WIDE, 0.8);
		UiDimensionProvider provider = new UiDimensionProvider(layoutSettings);

		provider.setRuntimeGuiScale(0.75);

		assertEquals(0.75, provider.effectiveScale(), 0.0001);
	}

	@Test
	void pitchProviderUsesPitchScaleAndLayoutPitchMultiplier() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.WIDE, 0.8);

		assertEquals(1.9, pitchDimensionProvider(layoutSettings).effectiveScale(), 0.0001);
	}

	@Test
	void dugoutProviderUsesDugoutScaleAndLayoutDugoutMultiplier() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.WIDE, 0.8);

		assertEquals(1.0, new DugoutDimensionProvider(layoutSettings).effectiveScale(), 0.0001);
	}

	@Test
	void dugoutProviderUsesRuntimeDugoutScaleAndLayoutDugoutMultiplier() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.WIDE, 0.8);
		DugoutDimensionProvider provider = new DugoutDimensionProvider(layoutSettings);

		provider.setRuntimeDugoutScale(0.75);

		assertEquals(0.9375, provider.effectiveScale(), 0.0001);
	}

	@Test
	void cacheKeyChangesWhenEffectiveScaleChanges() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0);
		PitchViewport pitchViewport = new PitchViewport(layoutSettings);
		PitchDimensionProvider provider = new PitchDimensionProvider(layoutSettings, pitchViewport);
		String initialKey = provider.cacheKey();

		pitchViewport.setRuntimePitchScale(1.5);

		assertNotEquals(initialKey, provider.cacheKey());
	}

	@Test
	void pitchProviderUsesViewportRuntimePitchScale() {
		LayoutSettings layoutSettings = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0);
		PitchViewport pitchViewport = new PitchViewport(layoutSettings);
		PitchDimensionProvider provider = new PitchDimensionProvider(layoutSettings, pitchViewport);

		pitchViewport.setRuntimePitchScale(1.5);

		assertEquals(1.5, provider.effectiveScale(), 0.0001);
		assertEquals(1.0, layoutSettings.getGuiScale(), 0.0001);
	}

	private PitchDimensionProvider pitchDimensionProvider(LayoutSettings layoutSettings) {
		PitchViewport pitchViewport = new PitchViewport(layoutSettings);
		return new PitchDimensionProvider(layoutSettings, pitchViewport);
	}
}
