package com.fumbbl.ffb.client.ui;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.DugoutDimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.layout.ClientLayoutResult;
import com.fumbbl.ffb.client.layout.LayoutAreas;
import com.fumbbl.ffb.client.util.MarkerService;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SideBarComponentTest {
	@Test
	void initialLayoutUsesCalculatedScaleWithoutRefreshingBeforeClientInterfaceExists() {
		LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, 0.665,
				new EnumMap<>(ClientLayout.class), false, false, false);
		LayoutAreas layoutAreas = LayoutAreas.forSettings(settings);
		ClientLayoutResult result = layoutAreas.calculate(layoutAreas.defaultContentSize());
		UiDimensionProvider uiDimensions = new UiDimensionProvider(settings.getLayout(), result.runtimeGuiScale());
		DugoutDimensionProvider dugoutDimensions = new DugoutDimensionProvider(uiDimensions);
		FantasyFootballClient client = mock(FantasyFootballClient.class);
		SideBarComponent sidebar = new SideBarComponent(client, true, uiDimensions, dugoutDimensions,
				new StyleProvider(), new FontCache(), new MarkerService());

		sidebar.initLayout();

		assertFalse(sidebar.resizeIfNeeded());
		verify(client, never()).getUserInterface();
	}
}
