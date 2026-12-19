package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import static java.awt.GridBagConstraints.VERTICAL;

final class PortraitLayout extends ClientLayoutManager {

	private boolean flexibleResize;

	PortraitLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		flexibleResize = settings.isFlexiblePortraitResize();

		setContent(
				column(
						row(homeSidebar, field, awaySidebar),
						score,
						expand(row(expand(log), expand(chat)))),
				VERTICAL);
	}

	@Override
	protected boolean preservePitchSize() {
		return false;
	}

	@Override
	public void settingsChanged(LayoutSettings settings) {
		flexibleResize = settings.isFlexiblePortraitResize();
		guiScaleChanged(settings.getGuiScale());
	}

	@Override
	protected int contentHeight() {
		return flexibleResize ? desktop.getHeight() : super.contentHeight();
	}

}