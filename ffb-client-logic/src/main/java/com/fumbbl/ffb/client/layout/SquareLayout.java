package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import static java.awt.GridBagConstraints.HORIZONTAL;

final class SquareLayout extends ClientLayoutManager {

	private boolean flexibleResize;

	SquareLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		flexibleResize = settings.isFlexibleSquareResize();

		setContent(
				row(
						row(homeSidebar, field, awaySidebar),
						expand(column(
								expand(log),
								score,
								expand(chat)))),
				HORIZONTAL);
	}

	@Override
	public void settingsChanged(LayoutSettings settings) {
		flexibleResize = settings.isFlexibleSquareResize();
		guiScaleChanged(settings.getGuiScale());
	}

	@Override
	protected void layoutContent(int width) {
		super.layoutContent(flexibleResize ? desktop.getWidth() : width);
	}

	@Override
	protected boolean preserveWidth() {
		return true;
	}

}