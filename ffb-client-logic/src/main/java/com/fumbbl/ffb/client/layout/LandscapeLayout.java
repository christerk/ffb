package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;

import static com.fumbbl.ffb.client.Component.SIDEBAR;

import com.fumbbl.ffb.CommonProperty;

final class LandscapeLayout extends ClientLayoutManager {

	private double pitchFactor;
	private final LogDividerComponent logDivider = new LogDividerComponent(this);
	private final CommonProperty pitchFactorProperty;
	private static final double DEFAULT_PITCH_FACTOR = 1.0;

	LandscapeLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		if (layout == ClientLayout.WIDE) {
			pitchFactorProperty = CommonProperty.SETTING_WIDE_PITCH_FACTOR;
		} else {
			pitchFactorProperty = CommonProperty.SETTING_LANDSCAPE_PITCH_FACTOR;
		}

		pitchFactor = Double.parseDouble(userInterface.getClient().getProperty(pitchFactorProperty));

		JPanel logChat = new JPanel(new BorderLayout());
		logChat.add(log, BorderLayout.WEST);
		logChat.add(chat, BorderLayout.CENTER);

		JPanel information = new JPanel(new BorderLayout());
		information.add(score, BorderLayout.NORTH);
		information.add(logChat, BorderLayout.CENTER);

		JPanel middle = new JPanel(new BorderLayout());
		middle.add(field, BorderLayout.NORTH);
		middle.add(information, BorderLayout.CENTER);

		content.add(homeSidebar, BorderLayout.WEST);
		content.add(middle, BorderLayout.CENTER);
		content.add(awaySidebar, BorderLayout.EAST);
	}

	@Override
	protected double referenceWidth() {
		return 2 * sidebarWidth * guiScale + pitch.width * pitchFactor;
	}

	@Override
	protected int referenceHeight() {
		return SIDEBAR.dimension(layout).height;
	}

	@Override
	public double pitchScale() {
		return pitchFactor * viewportScale;
	}

	void savePitchFactor() {
		double saved = Double.parseDouble(userInterface.getClient().getProperty(pitchFactorProperty));

		if (pitchFactor != saved) {
			userInterface.getClient().setProperty(pitchFactorProperty, Double.toString(pitchFactor));
			userInterface.getClient().saveUserSettings(false);
		}
	}

	public double getPitchFactor() {
		return pitchFactor;
	}

	public void dividerDragged(int requestedHeight) {
		if (requestedHeight <= 0 || requestedHeight >= content.getHeight() - score.getHeight()) {
			return;
		}

		// Constrain the pitch width to the available screen or window width,
		// preserving the viewport scale and reserving space for both sidebars.
		int maximumWidth = userInterface.getWindowSizing().maximumContentWidth();

		double maximumPitchWidth = maximumWidth - 2 * sidebarWidth * runtimeGuiScale();

		if (maximumPitchWidth <= 0) {
			return;
		}

		double maximumFactor = maximumPitchWidth / (pitch.width * viewportScale);
		double requestedFactor = requestedHeight / (pitch.height * viewportScale);

		pitchFactor = Math.min(requestedFactor, maximumFactor);

		resizeWidth();
	}

	@Override
	public void guiScaleChanged(double scale) {
		guiScale = scale;
		resizeWidth();
	}

	private void resizeWidth() {
		Dimension size = new Dimension(contentWidth(), desktop.getHeight());

		userInterface.getWindowSizing().setContentSize(size);

		applyLayout();
	}

	@Override
	public void resetWindowSize() {
		pitchFactor = DEFAULT_PITCH_FACTOR;
		super.resetWindowSize();
		savePitchFactor();
	}

	@Override
	protected void sizeComponents(int width, int height) {
		double gui = runtimeGuiScale();

		int sidebar = (int) (sidebarWidth * gui);
		int scoreHeight = (int) (scoreBoard.height * gui);
		int pitchHeight = (int) Math.round(pitch.height * pitchScale());

		setPreferredSize(homeSidebar, sidebar, height);
		setPreferredSize(awaySidebar, sidebar, height);
		setPreferredSize(field, 0, pitchHeight);
		setPreferredSize(score, 0, scoreHeight);
		setPreferredSize(log, (width - 2 * sidebar) / 2, 0);
	}

	@Override
	public void install() {
		desktop.add(logDivider, -1);
		super.install();
	}

	@Override
	public void uninstall() {
		desktop.remove(logDivider);
		super.uninstall();
	}

	@Override
	protected void applyLayout() {
		super.applyLayout();

		logDivider.positionAt(userInterface.getPitchViewport().viewportBounds());
	}
}