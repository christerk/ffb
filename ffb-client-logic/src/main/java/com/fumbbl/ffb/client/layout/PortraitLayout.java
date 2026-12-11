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
						rectangle(HOME_SIDEBAR).fillHeight().shrinkHeight(),
						proportional(FIELD),
						rectangle(AWAY_SIDEBAR).fillHeight().shrinkHeight()),
				rectangle(SCORE).fillWidth().shrinkWidth(),
				row(
						rectangle(LOG), rectangle(CHAT)).fillWidth().fillHeight().shrinkWidth());

		reference = composition.sizeAtHeight(composition.referenceSize().height, settings.getGuiScale());
	}

	@Override
	protected LayoutBox.Size defaultReferenceContentSize() {
		return reference;
	}

	@Override
	protected boolean isFlexibleResize() {
		return settings.isFlexiblePortraitResize();
	}
}
