package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import javax.swing.JPanel;
import java.awt.BorderLayout;

final class SquareLayout extends ClientLayoutManager {

	private final JPanel topRow;

	private boolean flexibleResize;

	SquareLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		flexibleResize = settings.isFlexibleSquareResize();

		topRow = row(
				row(homeSidebar, field, awaySidebar),
				column(log, column(score, chat)));

		content.add(topRow, BorderLayout.NORTH);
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

	@Override
	protected void sizeComponents(int width, int height) {
		double gui = runtimeGuiScale();
		double scale = pitchScale();

		int sidebar = (int) (sidebarWidth * gui);
		int scoreHeight = (int) (scoreBoard.height * gui);
		int pitchHeight = (int) Math.round(pitch.height * scale);
		int pitchWidth = (int) Math.round(pitch.width * scale);

		setPreferredSize(homeSidebar, sidebar, pitchHeight);
		setPreferredSize(awaySidebar, sidebar, pitchHeight);
		setPreferredSize(score, 0, scoreHeight);
		setPreferredSize(log, 0, (pitchHeight - scoreHeight) / 2);

		setPreferredSize(field, pitchWidth, pitchHeight);
		setPreferredSize(topRow, width, pitchHeight);
	}
}