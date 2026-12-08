package com.fumbbl.ffb.client;

import com.fumbbl.ffb.IClientPropertyValue;

import java.util.EnumMap;

public class LayoutSettings {

	public static final double MIN_GUI_SCALE = 0.25;
	public static final double MAX_GUI_SCALE = 1.0;
	public static final int SIDEBAR_WIDTH_L = 145;
	public static final int SIDEBAR_WIDTH_P = 165;
	public static final int BASE_SQUARE_SIZE = 30;
	public static final int TITLE_BAR_HEIGHT = 29;

	private final ClientLayout layout;
	private final double guiScale;
	private final EnumMap<ClientLayout, Double> dividerScales;
	private final boolean preservePitchSize;
	private final boolean flexiblePortraitResize;
	private final boolean flexibleSquareResize;

	public LayoutSettings(ClientLayout layout, double guiScale,
			EnumMap<ClientLayout, Double> dividerScales,
			boolean preservePitchSize,
			boolean flexiblePortraitResize,
			boolean flexibleSquareResize) {

		this.layout = layout;
		this.guiScale = Double.isFinite(guiScale)
				? Math.max(MIN_GUI_SCALE, Math.min(guiScale, MAX_GUI_SCALE))
				: MAX_GUI_SCALE;

		this.dividerScales = new EnumMap<>(dividerScales);
		this.preservePitchSize = preservePitchSize;
		this.flexiblePortraitResize = flexiblePortraitResize;
		this.flexibleSquareResize = flexibleSquareResize;
	}

	public ClientLayout getLayout() {
		return layout;
	}

	public double getGuiScale() {
		return guiScale;
	}

	public Double getDividerScale() {
		return dividerScales.get(layout);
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

	public boolean isFlexibleSquareResize() {
		return flexibleSquareResize;
	}

	public LayoutSettings withLayoutAndGuiScale(ClientLayout layout, double guiScale) {
		return new LayoutSettings(layout, guiScale, dividerScales,
				preservePitchSize, flexiblePortraitResize, flexibleSquareResize);
	}

	public LayoutSettings withDividerScale(Double dividerScale) {
		EnumMap<ClientLayout, Double> scales = new EnumMap<>(dividerScales);

		if (dividerScale == null) {
			scales.remove(layout);
		} else {
			scales.put(layout, dividerScale);
		}

		return new LayoutSettings(layout, guiScale, scales, preservePitchSize, flexiblePortraitResize,
				flexibleSquareResize);
	}

	public static ClientLayout parseLayout(String orientation) {
		if (orientation != null) {
			switch (orientation) {
				case IClientPropertyValue.SETTING_LAYOUT_PORTRAIT:
					return ClientLayout.PORTRAIT;
				case IClientPropertyValue.SETTING_LAYOUT_SQUARE:
					return ClientLayout.SQUARE;
				case IClientPropertyValue.SETTING_LAYOUT_WIDE:
					return ClientLayout.WIDE;
			}
		}
		return ClientLayout.LANDSCAPE;
	}

}
