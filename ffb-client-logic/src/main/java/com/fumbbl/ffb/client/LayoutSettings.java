package com.fumbbl.ffb.client;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.IClientPropertyValue;

import java.util.EnumMap;

public class LayoutSettings {

	public static final double MIN_GUI_SCALE = 0.25;
	public static final double MAX_GUI_SCALE = 1.0;
	public static final int SIDEBAR_WIDTH_L = 145;
	public static final int SIDEBAR_WIDTH_P = 165;
	public static final int BASE_SQUARE_SIZE = 30;

	private final ClientLayout layout;
	private final double guiScale;
	private final EnumMap<ClientLayout, Double> dividerOffsets = new EnumMap<>(ClientLayout.class);
	private final boolean preservePitchSize;
	private final boolean flexiblePortraitResize;
	private final boolean flexibleSquareResize;

	public LayoutSettings(ClientLayout layout, double guiScale, boolean preservePitchSize, boolean flexiblePortraitResize,
			boolean flexibleSquareResize) {

		this.layout = layout;
		this.guiScale = guiScale;
		this.preservePitchSize = preservePitchSize;
		this.flexiblePortraitResize = flexiblePortraitResize;
		this.flexibleSquareResize = flexibleSquareResize;
	}

	public static LayoutSettings load(FantasyFootballClient client) {
		String layoutSetting = client.getProperty(CommonProperty.SETTING_UI_LAYOUT);
		String scaleSetting = client.getProperty(CommonProperty.SETTING_GUI_SCALE_FACTOR);
		String preserveSetting = client.getProperty(CommonProperty.SETTING_PRESERVE_PITCH_SIZE);
		String portraitSetting = client.getProperty(CommonProperty.SETTING_FLEXIBLE_PORTRAIT_RESIZE);
		String squareSetting = client.getProperty(CommonProperty.SETTING_FLEXIBLE_SQUARE_RESIZE);

		return new LayoutSettings(
				parseLayout(layoutSetting),
				Double.parseDouble(scaleSetting),
				IClientPropertyValue.SETTING_PRESERVE_PITCH_SIZE_ON.equals(preserveSetting),
				IClientPropertyValue.SETTING_FLEXIBLE_PORTRAIT_RESIZE_ON.equals(portraitSetting),
				IClientPropertyValue.SETTING_FLEXIBLE_SQUARE_RESIZE_ON.equals(squareSetting));
	}

	public ClientLayout getLayout() {
		return layout;
	}

	public double getGuiScale() {
		return guiScale;
	}

	public double getDividerOffset() {
		return dividerOffsets.getOrDefault(layout, 0.0);
	}

	public void setDividerOffset(double offset) {
		dividerOffsets.put(layout, offset);
	}

	public boolean isPreservePitchSize() {
		return preservePitchSize;
	}

	public static double parseGuiScale(String value) {
		try {
			return value == null ? MAX_GUI_SCALE : Double.parseDouble(value);
		} catch (NumberFormatException ignored) {
			return MAX_GUI_SCALE;
		}
	}

	public boolean isFlexiblePortraitResize() {
		return flexiblePortraitResize;
	}

	public boolean isFlexibleSquareResize() {
		return flexibleSquareResize;
	}

	public static ClientLayout parseLayout(String orientation) {
		for (ClientLayout layout : ClientLayout.values()) {
			if (layout.getPropertyValue().equals(orientation)) {
				return layout;
			}
		}

		return ClientLayout.LANDSCAPE;
	}

}
