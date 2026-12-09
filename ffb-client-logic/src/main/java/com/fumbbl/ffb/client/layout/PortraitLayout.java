package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import static com.fumbbl.ffb.client.layout.LayoutAreas.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutBox.row;
import static com.fumbbl.ffb.client.layout.LayoutBox.column;

final class PortraitLayout extends LayoutAreas {

	private final LayoutBox.Size reference;

	PortraitLayout(LayoutSettings settings) {
		super(settings);

		composition = column(
				row(
						rectangle(HOME_SIDEBAR).fillHeight(0),
						proportional(FIELD),
						rectangle(AWAY_SIDEBAR).fillHeight(0)),
				rectangle(SCORE).fillWidth(0),
				row(LOG_CHAT_GAP, PANEL_BORDER, PANEL_BORDER,
						rectangle(LOG).fillWidth(0).fillHeight(),
						rectangle(CHAT).fillWidth(0).fillHeight()).fillWidth().fillHeight())
				.fillHeight();

		reference = composition.sizeAtHeight(
				composition.referenceSize().height,
				settings.getGuiScale());
	}

	@Override
	protected LayoutBox.Size referenceContentSize() {
		return reference;
	}

	@Override
	protected boolean isFlexibleResize() {
		return settings.isFlexiblePortraitResize();
	}
}