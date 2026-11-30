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

		double viewportScale = viewportScale(availableSize, reference);
		double guiScale = layoutSettings.getGuiScale() * viewportScale;

		Rectangle layoutBounds = calculateLayoutBounds(layout, availableSize, reference, viewportScale);

		LayoutAreas areas = LayoutAreas.arrange(layoutSettings, layoutBounds,
				sidebar, pitch, score, log, chat, guiScale);

		Dimension reserveBox = scale(Component.BOX.dimension(layout), guiScale);
		Rectangle homeReserveBox = new Rectangle(areas.homeRail.getLocation(), reserveBox);

		return new ClientLayoutResult(
				availableSize,
				layoutBounds,
				viewportScale,
				areas.pitch,
				areas.homeRail,
				homeReserveBox,
				areas.awayRail,
				areas.score,
				areas.log,
				areas.chat,
				areas.logDivider,
				areas.pitchScale,
				guiScale,
				guiScale);
	}

	public double guiScale(LayoutSettings settings, Dimension availableSize) {
		return settings.getGuiScale() * viewportScale(availableSize, defaultContentSize(settings));
	}

	private double viewportScale(Dimension availableSize, Dimension reference) {
		return Math.min(
				(double) availableSize.width / reference.width,
				(double) availableSize.height / reference.height);
	}

	public Dimension minimumContentSize(LayoutSettings layoutSettings) {
		return scale(defaultContentSize(layoutSettings), MINIMUM_VIEWPORT_FRACTION);
	}

	public Dimension defaultContentSize(LayoutSettings settings) {
		ClientLayout layout = settings.getLayout();

		return LayoutAreas.referenceContentSize(layout,
				Component.SIDEBAR.dimension(layout),
				Component.FIELD.dimension(layout),
				Component.SCORE_BOARD.dimension(layout),
				Component.LOG.dimension(layout),
				Component.CHAT.dimension(layout));
	}

	private Dimension scale(Dimension dimension, double scale) {
		return new Dimension(
				(int) (dimension.width * scale),
				(int) (dimension.height * scale));
	}

	public double logHeightScaleAfterDrag(LayoutSettings settings, double guiScale, int delta) {
		ClientLayout layout = settings.getLayout();

		double referenceHeight = Math.max(
				Component.LOG.dimension(layout).height,
				Component.CHAT.dimension(layout).height);

		double scale = settings.getLogHeightScale() - delta / (referenceHeight * guiScale);

		return Math.max(0.25, Math.min(1.5, scale));
	}

	private Rectangle calculateLayoutBounds(ClientLayout layout, Dimension content,
			Dimension reference, double viewportScale) {

		if (layout != ClientLayout.LANDSCAPE && layout != ClientLayout.WIDE) {
			return new Rectangle(content);
		}

		int width = (int) (reference.width * viewportScale);
		int height = (int) (reference.height * viewportScale);
		int x = (content.width - width) / 2;

		return new Rectangle(x, 0, width, height);
	}

}
