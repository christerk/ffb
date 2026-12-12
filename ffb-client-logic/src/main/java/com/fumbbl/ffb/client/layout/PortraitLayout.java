package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutCalculator.row;
import static com.fumbbl.ffb.client.layout.LayoutCalculator.column;

final class PortraitLayout extends ClientLayoutManager {

	private final LayoutCalculator.Size reference;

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
	protected LayoutCalculator.Size defaultReferenceContentSize() {
		return reference;
	}

	@Override
	protected boolean isFlexibleResize() {
		return settings.isFlexiblePortraitResize();
	}
}
