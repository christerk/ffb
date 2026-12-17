package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import static com.fumbbl.ffb.client.Component.LOG;

final class PortraitLayout extends ClientLayoutManager {

	private final int logHeight;
	private boolean flexibleResize;

	PortraitLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		logHeight = LOG.dimension(layout).height;
		flexibleResize = settings.isFlexiblePortraitResize();

		JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		top.add(homeSidebar);
		top.add(field);
		top.add(awaySidebar);

		JPanel logChat = new JPanel(new BorderLayout());
		logChat.add(log, BorderLayout.WEST);
		logChat.add(chat, BorderLayout.CENTER);

		JPanel information = new JPanel(new BorderLayout());
		information.add(score, BorderLayout.NORTH);
		information.add(logChat, BorderLayout.CENTER);

		content.add(top, BorderLayout.NORTH);
		content.add(information, BorderLayout.CENTER);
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

		int rowWidth = super.contentWidth();
		int sidebar = (int) (sidebarWidth * gui);
		int scoreHeight = (int) (scoreBoard.height * gui);
		int pitchHeight = (int) Math.round(referencePitchHeight() * viewportScale);

		setPreferredSize(homeSidebar, sidebar, pitchHeight);
		setPreferredSize(awaySidebar, sidebar, pitchHeight);
		setPreferredSize(field, rowWidth - 2 * sidebar, pitchHeight);
		setPreferredSize(score, 0, scoreHeight);
		setPreferredSize(log, width / 2, 0);
	}
}