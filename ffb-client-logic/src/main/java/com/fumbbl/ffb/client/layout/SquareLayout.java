package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import static com.fumbbl.ffb.client.layout.LayoutAreas.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutBox.row;
import static com.fumbbl.ffb.client.layout.LayoutBox.column;

final class SquareLayout extends LayoutAreas {

	SquareLayout(LayoutSettings settings) {
		super(settings);

		composition = row(
				rectangle(HOME_SIDEBAR).fillHeight(0),
				proportional(FIELD),
				rectangle(AWAY_SIDEBAR).fillHeight(0),
				column(0, PANEL_BORDER, PANEL_BORDER,
						rectangle(LOG).fillWidth().fillHeight(0),
						rectangle(SCORE).fillWidth(),
						rectangle(CHAT).fillWidth().fillHeight(0)).fillWidth().fillHeight())
				.fillWidth();
	}

	@Override
	protected boolean isFlexibleResize() {
		return settings.isFlexibleSquareResize();
	}
}