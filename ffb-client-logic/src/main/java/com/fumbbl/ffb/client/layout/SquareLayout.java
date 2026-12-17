package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import java.awt.BorderLayout;

final class SquareLayout extends ClientLayoutManager {

	private boolean flexibleResize;

	SquareLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		flexibleResize = settings.isFlexibleSquareResize();

		content.add(
				row(
						row(homeSidebar, field, awaySidebar),
						column(log, score, chat)),
				BorderLayout.NORTH);
	}

	@Override
	protected double referenceWidth() {
		return pitch.width + 2 * sidebarWidth + scoreBoard.width;
	}

	@Override
	protected int referenceHeight() {
		return pitch.height;
	}

	@Override
	public double pitchScale() {
		if (!flexibleResize) {
			return viewportScale;
		}

		double reservedWidth = (2 * sidebarWidth + scoreBoard.width) * runtimeGuiScale();

		return Math.min(
				(desktop.getWidth() - reservedWidth) / pitch.width,
				(double) desktop.getHeight() / pitch.height);
	}

	@Override
	public void settingsChanged(LayoutSettings settings) {
		flexibleResize = settings.isFlexibleSquareResize();
		guiScaleChanged(settings.getGuiScale());
	}

	@Override
	protected int contentWidth() {
		return flexibleResize ? desktop.getWidth() : super.contentWidth();
	}

	@Override
	protected int contentHeight() {
		return flexibleResize ? desktop.getHeight() : super.contentHeight();
	}

}