package com.fumbbl.ffb.client;

import java.util.EnumMap;

public class LayoutSettings {

	public static final double MIN_GUI_SCALE = 0.25;
	public static final double MAX_GUI_SCALE = 1.0;
	public static final int SIDEBAR_WIDTH_L = 145;
	public static final int SIDEBAR_WIDTH_P = 165;
	public static final int BASE_SQUARE_SIZE = 30;
	public static final int TITLE_BAR_HEIGHT = 29;

	private double guiScale;
	private ClientLayout layout;
	private final EnumMap<ClientLayout, Double> dividerScales = new EnumMap<>(ClientLayout.class);
	private boolean preservePitchSize = false; // TODO: add settings to menu
	private boolean flexiblePortraitResize = false; // TODO: add settings to menu
	private boolean flexibleSquareResize = false; // TODO: add settings to menu

	public LayoutSettings(ClientLayout layout, double guiScale) {
		this.layout = layout;
		setGuiScale(guiScale);
	}

	public ClientLayout getLayout() {
		return layout;
	}

	public void setLayout(ClientLayout layout) {
		this.layout = layout;
	}

	public void setGuiScale(double guiScale) {
		this.guiScale = Double.isFinite(guiScale)
				? Math.max(MIN_GUI_SCALE, Math.min(guiScale, MAX_GUI_SCALE))
				: MAX_GUI_SCALE;
	}

	public double getGuiScale() {
		return guiScale;
	}

	public Double getDividerScale() {
		return dividerScales.get(layout);
	}

	public void setDividerScale(Double dividerScale) {
		if (dividerScale != null
				&& (!Double.isFinite(dividerScale) || dividerScale <= 0)) {
			throw new IllegalArgumentException("Invalid divider scale");
		}

		if (dividerScale == null) {
			dividerScales.remove(layout);
		} else {
			dividerScales.put(layout, dividerScale);
		}
	}

	public boolean isPreservePitchSize() {
		return preservePitchSize;
	}

	public void setPreservePitchSize(boolean preservePitchSize) {
		this.preservePitchSize = preservePitchSize;
	}

	public static double parseGuiScale(String value) {
		try {
			return value == null ? MAX_GUI_SCALE : Double.parseDouble(value);
		} catch (NumberFormatException ignored) {
			return MAX_GUI_SCALE;
		}
	}

	public double getDugoutScale() {
		return getGuiScale();
	}

	public double effectivePitchScale() {
		return layout.getPitchScale();
	}

	public double effectiveDugoutScale() {
		return getDugoutScale() * layout.getDugoutScale();
	}

	public boolean isFlexiblePortraitResize() {
		return flexiblePortraitResize;
	}

	public void setFlexiblePortraitResize(boolean flexiblePortraitResize) {
		this.flexiblePortraitResize = flexiblePortraitResize;
	}

	public boolean isFlexibleSquareResize() {
		return flexibleSquareResize;
	}

	public void setFlexibleSquareResize(boolean flexibleSquareResize) {
		this.flexibleSquareResize = flexibleSquareResize;
	}

}
