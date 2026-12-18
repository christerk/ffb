package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import static java.awt.GridBagConstraints.VERTICAL;

import static com.fumbbl.ffb.client.Component.LOG;

final class PortraitLayout extends ClientLayoutManager {

	private final int logHeight;
	private boolean flexibleResize;

	PortraitLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		logHeight = LOG.dimension(layout).height;
		flexibleResize = settings.isFlexiblePortraitResize();

		setContent(
				column(
						row(homeSidebar, field, awaySidebar),
						score,
						expand(row(expand(log), expand(chat)))),
				VERTICAL);
	}

	private double referencePitchHeight() {
		return referenceHeight() - (scoreBoard.height + logHeight) * guiScale;
	}

	@Override
	protected double referenceWidth() {
		return 2 * sidebarWidth * guiScale
				+ referencePitchHeight() * pitch.width / pitch.height;
	}

	@Override
	protected int referenceHeight() {
		return pitch.height + scoreBoard.height + logHeight;
	}

	@Override
	public double pitchScale() {
		return referencePitchHeight() * viewportScale / pitch.height;
	}

	@Override
	public void guiScaleChanged(double scale) {
		guiScale = scale;
		viewportScale = calculateViewportScale(desktop.getSize());
		applyLayout();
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