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

		LayoutAreas areas = LayoutAreas.arrange(settings, layoutBounds,
				sidebar, pitch, score, log, chat,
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

		ClientLayout layout = settings.getLayout();

		if (layout != ClientLayout.LANDSCAPE && layout != ClientLayout.WIDE) {
			return new Rectangle(content);
		}

		int width = (int) allocatedWidth;
		int height = (int) allocatedHeight;

		if (settings.getDividerScale() != null) {
			width = (int) Math.round(allocatedWidth);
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

		if (maximumViewportWidth <= 0 || (layout != ClientLayout.LANDSCAPE && layout != ClientLayout.WIDE)
				|| targetPitchHeight == current.fieldBounds().height) {
			return null;
		}

		Dimension sidebar = Component.SIDEBAR.dimension(layout);
		Dimension pitch = Component.FIELD.dimension(layout);
		Dimension score = Component.SCORE_BOARD.dimension(layout);
		Dimension log = Component.LOG.dimension(layout);
		Dimension chat = Component.CHAT.dimension(layout);

		double viewportScale = current.viewportScale();
		double guiScale = current.runtimeGuiScale();

		double offset = LayoutAreas.manualPitchScaleOffset(settings, sidebar, pitch);

		double referenceRailWidth = 2 * sidebar.width;

		// Convert actual pitch height into divider-scale coordinates.
		double currentScale = current.pitchScale() / viewportScale - offset;

		double requestedScale = targetPitchHeight / (pitch.height * viewportScale) - offset;

		// Physical limits expressed directly as divider scales.
		double verticalLimit = LayoutAreas.manualPitchHeightLimit(current.layoutBounds().height, score, log, chat,
				guiScale);

		double maximumVerticalScale = verticalLimit / (pitch.height * viewportScale) - offset;

		double maximumHorizontalScale = (maximumViewportWidth / viewportScale - referenceRailWidth) / pitch.width;

		double maximumScale = Math.min(maximumVerticalScale, maximumHorizontalScale);

		if (maximumScale < MINIMUM_DIVIDER_SCALE) {
			return null;
		}

		double dividerScale = Math.max(MINIMUM_DIVIDER_SCALE,
				Math.min(maximumScale, requestedScale));

		// Do not move beyond the requested position or in the wrong direction.
		if (dividerScale == currentScale
				|| dividerScale < Math.min(currentScale, requestedScale)
				|| dividerScale > Math.max(currentScale, requestedScale)) {
			return null;
		}

		double requiredWidth = (pitch.width * dividerScale + referenceRailWidth) * viewportScale;

		// Coordinate the integer viewport width.
		Dimension viewport = current.contentSize();

		ReferenceSize reference = LayoutAreas.referenceContentSize(settings, sidebar, pitch, score, log, chat);

		boolean heightLimited = viewportScale == viewport.height / reference.height;

		int targetWidth = (int) Math.ceil(requiredWidth);

		if (heightLimited) {
			boolean hasSurplus = viewport.width > Math.ceil(reference.width * viewportScale);

			if (hasSurplus) {
				targetWidth = Math.max(viewport.width, targetWidth);
			}

			targetWidth = Math.min(targetWidth, maximumViewportWidth);
		} else {
			// Establish the feasible integer width range.
			int minimumWidth = (int) Math.ceil((pitch.width * MINIMUM_DIVIDER_SCALE + referenceRailWidth) * viewportScale);

			int maximumWidth = Math.min(maximumViewportWidth,
					(int) Math.floor((pitch.width * maximumVerticalScale + referenceRailWidth) * viewportScale));

			if (minimumWidth > maximumWidth) {
				return null;
			}

			targetWidth = Math.max(minimumWidth, Math.min(maximumWidth, targetWidth));

			// Derive the preference from the accepted integer width.
			// This prevents viewport-scale drift.
			dividerScale = (targetWidth / viewportScale - referenceRailWidth) / pitch.width;

			if ((requestedScale > currentScale && dividerScale <= currentScale)
					|| (requestedScale < currentScale && dividerScale >= currentScale)) {
				return null;
			}
		}

		return new DividerAdjustment(dividerScale, targetWidth);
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