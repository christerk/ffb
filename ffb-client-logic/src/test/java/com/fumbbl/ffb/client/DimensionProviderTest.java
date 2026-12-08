package com.fumbbl.ffb.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class DimensionProviderTest {

	@Test
	void uiProviderUsesGuiScale() {
		assertEquals(0.8, new UiDimensionProvider(ClientLayout.WIDE, 0.8).effectiveScale(), 0.0001);
	}

	@Test
	void uiProviderUsesConfiguredLayoutAndRuntimeGuiScale() {
		UiDimensionProvider provider = new UiDimensionProvider(ClientLayout.WIDE, 0.8);

		provider.configure(ClientLayout.PORTRAIT, 0.75);

		assertEquals(ClientLayout.PORTRAIT, provider.getLayout());
		assertEquals(0.75, provider.effectiveScale(), 0.0001);
	}

	@Test
	void pitchProviderUsesPitchScaleAndLayoutPitchMultiplier() {
		PitchDimensionProvider provider = new PitchDimensionProvider(new PitchViewport(ClientLayout.WIDE));

		assertEquals(1.9, provider.effectiveScale(), 0.0001);
	}

	@Test
	void dugoutProviderUsesGuiScaleAndLayoutDugoutMultiplier() {
		UiDimensionProvider dimensions = new UiDimensionProvider(ClientLayout.WIDE, 0.8);

		assertEquals(1.0, new DugoutDimensionProvider(dimensions).effectiveScale(), 0.0001);
	}

	@Test
	void dugoutProviderFollowsUiProviderLayoutAndRuntimeGuiScale() {
		UiDimensionProvider dimensions = new UiDimensionProvider(ClientLayout.LANDSCAPE, 0.8);
		DugoutDimensionProvider provider = new DugoutDimensionProvider(dimensions);

		dimensions.configure(ClientLayout.WIDE, 0.75);

		assertEquals(ClientLayout.WIDE, provider.getLayout());
		assertEquals(0.9375, provider.effectiveScale(), 0.0001);
	}

	@Test
	void cacheKeyChangesWhenEffectiveScaleChanges() {
		PitchViewport pitchViewport = new PitchViewport(ClientLayout.LANDSCAPE);
		PitchDimensionProvider provider = new PitchDimensionProvider(pitchViewport);
		String initialKey = provider.cacheKey();

		pitchViewport.configure(ClientLayout.LANDSCAPE, 1.5, pitchViewport.viewportBounds());

		assertNotEquals(initialKey, provider.cacheKey());
	}

	@Test
	void pitchProviderFollowsViewportLayoutAndRuntimePitchScale() {
		PitchViewport pitchViewport = new PitchViewport(ClientLayout.LANDSCAPE);
		PitchDimensionProvider provider = new PitchDimensionProvider(pitchViewport);

		pitchViewport.configure(ClientLayout.PORTRAIT, 1.5, pitchViewport.viewportBounds());

		assertEquals(ClientLayout.PORTRAIT, provider.getLayout());
		assertEquals(1.5, provider.effectiveScale(), 0.0001);
	}
}
