package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

final class PortraitLayout extends ClientLayoutManager {

	PortraitLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		setContent(
				column(
						row(homeSidebar, field, awaySidebar),
						score,
						expand(row(expand(log), expand(chat)))));
	}

	@Override
	protected boolean fillHeight() {
		return settings.isFlexiblePortraitResize();
	}

	@Override
	protected boolean preservePitchSize() {
		return false;
	}

}