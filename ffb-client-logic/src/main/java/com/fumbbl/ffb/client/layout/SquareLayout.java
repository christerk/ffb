package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import static com.fumbbl.ffb.client.layout.LayoutAreas.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutBox.row;
import static com.fumbbl.ffb.client.layout.LayoutBox.column;

final class SquareLayout extends LayoutAreas {

	SquareLayout(LayoutSettings settings) {
		super(settings);

		composition = row(
				rectangle(HOME_SIDEBAR).fillHeight().shrinkHeight(),
				proportional(FIELD),
				rectangle(AWAY_SIDEBAR).fillHeight().shrinkHeight(),
				column(
						rectangle(LOG).fillHeight().shrinkHeight(),
						rectangle(SCORE),
						rectangle(CHAT).fillHeight().shrinkHeight()).fillWidth());
	}

	@Override
	protected boolean isFlexibleResize() {
		return settings.isFlexibleSquareResize();
	}
}