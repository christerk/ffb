package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import java.awt.Dimension;
import static java.awt.GridBagConstraints.VERTICAL;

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

		setContent(
				row(
						homeSidebar,
						column(
								field,
								score,
								expand(row(expand(log), expand(chat)))),
						awaySidebar),
				VERTICAL);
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
		sizeComponents();

		int width = content.getPreferredSize().width;
		
		userInterface.getWindowSizing().setContentSize(new Dimension(width, desktop.getHeight()));

		layoutContent(width);
	}

	@Override
	public void resetWindowSize() {
		pitchFactor = DEFAULT_PITCH_FACTOR;
		super.resetWindowSize();
		savePitchFactor();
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
	protected void layoutContent(int width) {
		super.layoutContent(width);

		logDivider.positionAt(userInterface.getPitchViewport().viewportBounds());
	}

}