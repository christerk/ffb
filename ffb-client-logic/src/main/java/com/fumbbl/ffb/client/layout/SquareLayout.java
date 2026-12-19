package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import static java.awt.GridBagConstraints.HORIZONTAL;

final class SquareLayout extends ClientLayoutManager {

	SquareLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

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
	protected boolean fillWidth() {
		return settings.isFlexibleSquareResize();
	}

	@Override
	protected boolean preserveWidth() {
		return true;
	}

}