package com.fumbbl.ffb.client;

import com.fumbbl.ffb.IClientPropertyValue;

public enum ClientLayout {
	LANDSCAPE(false, IClientPropertyValue.SETTING_LAYOUT_LANDSCAPE),
	PORTRAIT(true, IClientPropertyValue.SETTING_LAYOUT_PORTRAIT),
	SQUARE(true, IClientPropertyValue.SETTING_LAYOUT_SQUARE),
	WIDE(false, IClientPropertyValue.SETTING_LAYOUT_WIDE, (double) 57 / 30, 1.25);

	private final boolean portrait;
	private final double pitchScale;
	private final double dugoutScale;
	private final String propertyValue;

	ClientLayout(boolean portrait, String propertyValue) {
		this(portrait, propertyValue, 1.0, 1.0);
	}

	ClientLayout(boolean portrait, String propertyValue, double pitchScale, double dugoutScale) {
		this.portrait = portrait;
		this.propertyValue = propertyValue;
		this.pitchScale = pitchScale;
		this.dugoutScale = dugoutScale;
	}

	public boolean isPortrait() {
		return portrait;
	}

	public double getPitchScale() {
		return pitchScale;
	}

	public double getDugoutScale() {
		return dugoutScale;
	}

	public String getPropertyValue() {
		return propertyValue;
	}
}
