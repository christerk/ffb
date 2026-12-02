package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.layout.LayoutAreas.ReferenceSize;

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
	private static final double MINIMUM_DIVIDER_SCALE = 0.5;

	public ClientLayoutResult calculate(LayoutSettings settings, Dimension availableSize) {

		ClientLayout layout = settings.getLayout();

		Dimension sidebar = Component.SIDEBAR.dimension(layout);
		Dimension pitch = Component.FIELD.dimension(layout);
		Dimension score = Component.SCORE_BOARD.dimension(layout);
		Dimension log = Component.LOG.dimension(layout);
		Dimension chat = Component.CHAT.dimension(layout);

		ReferenceSize reference = LayoutAreas.referenceContentSize(settings, sidebar, pitch, score, log, chat);

		double viewportScale = viewportScale(availableSize, reference);
		double guiScale = settings.getGuiScale() * viewportScale;

		double allocatedWidth = reference.width * viewportScale;
		double allocatedHeight = reference.height * viewportScale;

		Rectangle layoutBounds = calculateLayoutBounds(settings, availableSize, allocatedWidth, allocatedHeight);

		LayoutAreas areas = LayoutAreas.arrange(settings, layoutBounds, allocatedWidth, sidebar, pitch, score, log, chat,
				guiScale, viewportScale);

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
		return settings.getGuiScale() * viewportScale(availableSize, referenceContentSize(settings));
	}

	private double viewportScale(Dimension availableSize, ReferenceSize reference) {
		return Math.min(
				availableSize.width / reference.width,
				availableSize.height / reference.height);
	}

	private Rectangle calculateLayoutBounds(LayoutSettings settings,
			Dimension content, double allocatedWidth, double allocatedHeight) {

		int width = (int) Math.ceil(allocatedWidth);
		int height = (int) Math.ceil(allocatedHeight);

		switch (settings.getLayout()) {
			case LANDSCAPE:
			case WIDE:
				width = (int) allocatedWidth;
				height = (int) allocatedHeight;

				if (settings.getDividerScale() != null) {
					width = (int) Math.round(allocatedWidth);
				}
				break;

			case PORTRAIT:
				if (settings.isFlexiblePortraitResize()) {
					return new Rectangle(content);
				}
				break;

			case SQUARE:
				if (settings.isFlexibleSquareResize()) {
					return new Rectangle(content);
				}
				break;

			default:
				return new Rectangle(content);
		}

		int x = (content.width - width) / 2;

		return new Rectangle(x, 0, width, height);
	}

	public Dimension minimumContentSize(LayoutSettings settings) {
		ReferenceSize reference = referenceContentSize(settings);

		return new Dimension(
				(int) (reference.width * MINIMUM_VIEWPORT_FRACTION),
				(int) (reference.height * MINIMUM_VIEWPORT_FRACTION));
	}

	public Dimension defaultContentSize(LayoutSettings settings) {
		ReferenceSize reference = referenceContentSize(settings);

		return new Dimension(
				(int) Math.ceil(reference.width),
				(int) Math.ceil(reference.height));
	}

	private ReferenceSize referenceContentSize(LayoutSettings settings) {
		ClientLayout layout = settings.getLayout();

		return LayoutAreas.referenceContentSize(
				settings,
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

	public DividerAdjustment dividerAdjustment(LayoutSettings settings, ClientLayoutResult current, int targetPitchHeight,
			int maximumViewportWidth) {

		ClientLayout layout = settings.getLayout();

		if ((layout != ClientLayout.LANDSCAPE && layout != ClientLayout.WIDE)
				|| targetPitchHeight == current.fieldBounds().height) {
			return null;
		}

		Dimension sidebar = Component.SIDEBAR.dimension(layout);
		Dimension pitch = Component.FIELD.dimension(layout);
		Dimension score = Component.SCORE_BOARD.dimension(layout);
		Dimension log = Component.LOG.dimension(layout);
		Dimension chat = Component.CHAT.dimension(layout);

		double viewportScale = current.viewportScale();
		double aspectRatio = (double) pitch.width / pitch.height;
		double referenceRails = 2.0 * sidebar.width;
		double reservedRails = 2 * LayoutAreas.manualRailReservation(settings, sidebar, viewportScale);

		double maximumPitchHeight = LayoutAreas.manualPitchHeightLimit(
				current.layoutBounds().height, score, log, chat,
				current.runtimeGuiScale());

		int minimumWidth = (int) Math.ceil((pitch.width * MINIMUM_DIVIDER_SCALE + referenceRails) * viewportScale);

		int maximumWidth = Math.min(maximumViewportWidth,
				(int) Math.floor(maximumPitchHeight * aspectRatio + reservedRails));

		if (minimumWidth > maximumWidth) {
			return null;
		}

		int requestedWidth = (int) Math.ceil(targetPitchHeight * aspectRatio + reservedRails);

		int allocatedWidth = Math.max(minimumWidth, Math.min(maximumWidth, requestedWidth));

		double currentWidth = pitch.width * current.pitchScale() + reservedRails;

		if ((targetPitchHeight > current.fieldBounds().height && allocatedWidth <= currentWidth)
				|| (targetPitchHeight < current.fieldBounds().height && allocatedWidth >= currentWidth)) {
			return null;
		}

		double dividerScale = (allocatedWidth / viewportScale - referenceRails) / pitch.width;

		int viewportWidth = allocatedWidth;

		if (current.contentSize().width > current.layoutBounds().width + 1) {
			viewportWidth = Math.min(maximumViewportWidth, Math.max(viewportWidth, current.contentSize().width));
		}

		return new DividerAdjustment(dividerScale, viewportWidth);
	}

	public static final class DividerAdjustment {

		private final double dividerScale;
		private final int viewportWidth;

		private DividerAdjustment(double dividerScale, int viewportWidth) {
			this.dividerScale = dividerScale;
			this.viewportWidth = viewportWidth;
		}

		public double dividerScale() {
			return dividerScale;
		}

		public int viewportWidth() {
			return viewportWidth;
		}
	}
}