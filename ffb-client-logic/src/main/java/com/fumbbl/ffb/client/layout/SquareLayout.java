package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;

final class SquareLayout extends ClientLayoutManager {

	private final JPanel row = new JPanel(new BorderLayout());
	private final JPanel pitchRow = new JPanel(new BorderLayout());

	private boolean flexibleResize;

	SquareLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		flexibleResize = settings.isFlexibleSquareResize();

		pitchRow.add(homeSidebar, BorderLayout.WEST);
		pitchRow.add(field, BorderLayout.CENTER);
		pitchRow.add(awaySidebar, BorderLayout.EAST);

		JPanel scoreChat = new JPanel(new BorderLayout());
		scoreChat.add(score, BorderLayout.NORTH);
		scoreChat.add(chat, BorderLayout.CENTER);

		JPanel information = new JPanel(new BorderLayout());
		information.add(log, BorderLayout.NORTH);
		information.add(scoreChat, BorderLayout.CENTER);

		row.add(pitchRow, BorderLayout.WEST);
		row.add(information, BorderLayout.CENTER);

		content.add(row, BorderLayout.NORTH);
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
		int rowWidth = (int) Math.round(pitch.width * scale + 2 * sidebarWidth * gui);

		setPreferredSize(homeSidebar, sidebar, pitchHeight);
		setPreferredSize(awaySidebar, sidebar, pitchHeight);
		setPreferredSize(score, 0, scoreHeight);
		setPreferredSize(log, 0, (pitchHeight - scoreHeight) / 2);

		setPreferredSize(pitchRow, rowWidth, pitchHeight);
		setPreferredSize(row, width, pitchHeight);
	}
}