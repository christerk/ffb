package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import static com.fumbbl.ffb.client.Component.LOG;

final class PortraitLayout extends ClientLayoutManager {

	private final int logHeight;
	private boolean flexibleResize;

	PortraitLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		logHeight = LOG.dimension(layout).height;
		flexibleResize = settings.isFlexiblePortraitResize();

		content.add(
				column(
						row(homeSidebar, field, awaySidebar),
						column(score, row(log, chat))));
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

	@Override
	protected void sizeComponents(int width, int height) {
		double gui = runtimeGuiScale();
		double scale = pitchScale();

		int sidebar = (int) (sidebarWidth * gui);
		int scoreHeight = (int) (scoreBoard.height * gui);
		int pitchWidth = (int) Math.round(pitch.width * scale);
		int pitchHeight = (int) Math.round(pitch.height * scale);

		setPreferredSize(homeSidebar, sidebar, 0);
		setPreferredSize(awaySidebar, sidebar, 0);
		setPreferredSize(field, pitchWidth, pitchHeight);
		setPreferredSize(score, 0, scoreHeight);
		setPreferredSize(log, width / 2, 0);
	}
}