package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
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

	public ClientLayoutResult calculate(LayoutSettings layoutSettings, Dimension availableSize) {
		ClientLayout layout = layoutSettings.getLayout();
		Dimension sidebar = Component.SIDEBAR.dimension(layout);
		Dimension pitch = Component.FIELD.dimension(layout);
		Dimension score = Component.SCORE_BOARD.dimension(layout);
		Dimension log = Component.LOG.dimension(layout);
		Dimension chat = Component.CHAT.dimension(layout);
		Dimension reference = LayoutAreas.referenceContentSize(layout, sidebar, pitch, score, log, chat);
		double guiScale = guiScale(layoutSettings, availableSize, reference);

		LayoutAreas areas = LayoutAreas.arrange(layout, availableSize, sidebar, pitch, score, log, chat, guiScale);
		Dimension reserveBox = scale(Component.BOX.dimension(layout), guiScale);
		Rectangle homeReserveBox = new Rectangle(areas.homeRail.getLocation(), reserveBox);

		return new ClientLayoutResult(
			new Dimension(availableSize),
			areas.pitch,
			areas.homeRail,
			homeReserveBox,
			areas.awayRail,
			areas.score,
			areas.log,
			areas.chat,
			areas.pitchScale,
			guiScale,
			guiScale);
	}

	public double guiScale(LayoutSettings settings, Dimension availableSize) {
		return guiScale(settings, availableSize, defaultContentSize(settings));
	}

	private double guiScale(LayoutSettings settings, Dimension availableSize, Dimension reference) {
		double viewportScale = Math.min((double) availableSize.width / reference.width,
			(double) availableSize.height / reference.height);
		return settings.getGuiScale() * viewportScale;
	}

	private int scaled(int size, double scale) {
		return (int) (size * scale);
	}

	public Dimension minimumContentSize(LayoutSettings layoutSettings) {
		return scale(defaultContentSize(layoutSettings), MINIMUM_VIEWPORT_FRACTION);
	}

	public Dimension defaultContentSize(LayoutSettings settings) {
		return LayoutAreas.referenceContentSize(settings.getLayout(), unscaledDimension(settings, Component.SIDEBAR),
			unscaledDimension(settings, Component.FIELD), unscaledDimension(settings, Component.SCORE_BOARD),
			unscaledDimension(settings, Component.LOG), unscaledDimension(settings, Component.CHAT));
	}

	private Dimension unscaledDimension(LayoutSettings layoutSettings, Component component) {
		return component.dimension(layoutSettings.getLayout());
	}

	private Dimension scale(Dimension dimension, double scale) {
		return new Dimension(scaled(dimension.width, scale), scaled(dimension.height, scale));
	}

}
