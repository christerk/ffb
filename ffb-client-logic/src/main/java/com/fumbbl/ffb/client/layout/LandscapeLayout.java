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
		if (layout == ClientLayout.WIDE) {
			pitchDivider = new PitchDivider(this, CommonProperty.SETTING_WIDE_PITCH_FACTOR, 0.7, 1.10);
		} else {
			pitchDivider = new PitchDivider(this, CommonProperty.SETTING_LANDSCAPE_PITCH_FACTOR, 0.88, 1.40);
		}

		setContent(
				row(
						homeSidebar,
						column(
								field,
								score,
								expand(row(expand(log), expand(chat)))),
						awaySidebar));

		addOverlay(pitchDivider);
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
	protected void layoutContent(int width) {
		super.layoutContent(width);
		pitchDivider.position();
	}

}