package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Calculates the client layout for one content size.
 *
 * This class resolves configured component dimensions, arranges the major
 * layout areas, fits the pitch into its available area, and returns the bounds
 * consumed by Swing components and viewports.
 */

public class ClientLayoutCalculator {
	private static final double MINIMUM_VIEWPORT_FRACTION = 0.5;
	private static class PitchFit {

		private final Rectangle bounds;
		private final double scale;

		private PitchFit(Rectangle bounds, double scale) {
			this.bounds = bounds;
			this.scale = scale;
		}
	}

	public ClientLayoutResult calculate(LayoutSettings layoutSettings, Dimension availableSize) {
		double guiScale = guiScale(layoutSettings, availableSize);

		Dimension sidebar = dimension(layoutSettings, Component.SIDEBAR, guiScale);
		Dimension reserveBox = dimension(layoutSettings, Component.BOX, guiScale);
		Dimension score = dimension(layoutSettings, Component.SCORE_BOARD, guiScale);
		Dimension log = dimension(layoutSettings, Component.LOG, guiScale);
		Dimension chat = dimension(layoutSettings, Component.CHAT, guiScale);
		Dimension pitch = unscaledDimension(layoutSettings, Component.FIELD);

		Rectangle content = new Rectangle(availableSize);

		LayoutAreas areas = LayoutAreas.arrange(layoutSettings.getLayout(), content, sidebar.width, score, log, chat);
		PitchFit pitchFit = fitPitch(areas.pitchArea, pitch);
		LayoutAreas.HudBounds hudBounds = areas.placeHud(pitchFit.bounds, sidebar.height, reserveBox, score, log, chat);

		return new ClientLayoutResult(
			new Dimension(availableSize),
			pitchFit.bounds,
			hudBounds.homeRail,
			hudBounds.homeReserveBox,
			hudBounds.awayRail,
			hudBounds.score,
			hudBounds.log,
			hudBounds.chat,
			pitchFit.scale,
			guiScale,
			guiScale);
	}

	public double guiScale(LayoutSettings settings, Dimension availableSize) {
		Dimension defaults = defaultContentSize(settings);
		double viewportScale = Math.min((double) availableSize.width / defaults.width,
			(double) availableSize.height / defaults.height);
		return settings.getGuiScale() * viewportScale;
	}

	private PitchFit fitPitch(Rectangle pitchArea, Dimension pitch) {
		double scale = Math.min((double) pitchArea.width / pitch.width, (double) pitchArea.height / pitch.height);
		int pitchWidth = Math.max(1, scaled(pitch.width, scale));
		int pitchHeight = Math.max(1, scaled(pitch.height, scale));
		int pitchX = pitchArea.x + ((pitchArea.width - pitchWidth) / 2);
		int pitchY = pitchArea.y;
		return new PitchFit(new Rectangle(pitchX, pitchY, pitchWidth, pitchHeight), scale);
	}

	private int scaled(int size, double scale) {
		return (int) (size * scale);
	}

	public Dimension minimumContentSize(LayoutSettings layoutSettings) {
		return scale(defaultContentSize(layoutSettings), MINIMUM_VIEWPORT_FRACTION);
	}

	public Dimension defaultContentSize(LayoutSettings settings) {
		return LayoutAreas.naturalSize(settings.getLayout(), unscaledDimension(settings, Component.SIDEBAR),
			unscaledDimension(settings, Component.FIELD), unscaledDimension(settings, Component.SCORE_BOARD),
			unscaledDimension(settings, Component.LOG), unscaledDimension(settings, Component.CHAT));
	}

	private Dimension dimension(LayoutSettings layoutSettings, Component component, double scale) {
		return scale(unscaledDimension(layoutSettings, component), scale);
	}

	private Dimension unscaledDimension(LayoutSettings layoutSettings, Component component) {
		return component.dimension(layoutSettings.getLayout());
	}

	private Dimension scale(Dimension dimension, double scale) {
		return new Dimension(scaled(dimension.width, scale), scaled(dimension.height, scale));
	}

}
