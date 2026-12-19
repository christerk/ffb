package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import com.fumbbl.ffb.CommonProperty;

final class LandscapeLayout extends ClientLayoutManager {

	private final PitchDivider pitchDivider;

	LandscapeLayout(UserInterface userInterface, LayoutSettings settings) {
		super(userInterface, settings);

		// this will go once we work on wide layout.
		pitchDivider = new PitchDivider(this,
				layout == ClientLayout.WIDE
						? CommonProperty.SETTING_WIDE_PITCH_FACTOR
						: CommonProperty.SETTING_LANDSCAPE_PITCH_FACTOR);

		setContent(
				row(
						homeSidebar,
						column(
								field,
								score,
								expand(row(expand(log), expand(chat)))),
						awaySidebar));
	}

	@Override
	protected double pitchFactor() {
		return pitchDivider.pitchFactor();
	}

	@Override
	public void resetWindowSize() {
		pitchDivider.resetPitchFactor();
		super.resetWindowSize();
		pitchDivider.savePitchFactor();
	}

	@Override
	public void install() {
		desktop.add(pitchDivider, Integer.valueOf(-1));
		super.install();
	}

	@Override
	public void uninstall() {
		desktop.remove(pitchDivider);
		super.uninstall();
	}

	@Override
	protected void layoutContent(int width) {
		super.layoutContent(width);

		pitchDivider.positionAt(userInterface.getPitchViewport().viewportBounds());
	}

}