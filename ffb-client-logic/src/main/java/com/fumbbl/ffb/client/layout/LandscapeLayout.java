package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.geom.Rectangle2D;

import static com.fumbbl.ffb.client.layout.LayoutAreas.Area.*;
import static com.fumbbl.ffb.client.layout.LayoutBox.row;
import static com.fumbbl.ffb.client.layout.LayoutBox.column;

final class LandscapeLayout extends LayoutAreas {

	private static final int LOG_DIVIDER_WIDTH = 40;
	private static final int LOG_DIVIDER_HEIGHT = 5;

	private static final double MIN_LOG_HEIGHT_SCALE = 0.25;
	private static final double MINIMUM_DIVIDER_SCALE = 0.5;

	private final LayoutBox.Size reference;

	LandscapeLayout(LayoutSettings settings) {
		super(settings);

		LayoutBox log = rectangle(LOG).fillWidth(0).fillHeight();
		LayoutBox chat = rectangle(CHAT).fillWidth(0).fillHeight();

		Double dividerScale = settings.getDividerScale();

		if (dividerScale != null) {
			log.fillHeight(log.referenceSize().height * MIN_LOG_HEIGHT_SCALE);
			chat.fillHeight(chat.referenceSize().height * MIN_LOG_HEIGHT_SCALE);
		}

		composition = row(
				rectangle(HOME_SIDEBAR).fillHeight(0),
				column(
						proportional(FIELD),
						rectangle(SCORE).fillWidth(0),
						row(LOG_CHAT_GAP, PANEL_BORDER, PANEL_BORDER, log, chat)
								.fillWidth().fillHeight())
						.fillHeight(),
				rectangle(AWAY_SIDEBAR).fillHeight(0)).fillHeight();

		LayoutBox.Size nominal = composition.referenceSize();

		if (dividerScale == null) {
			reference = nominal;
		} else {
			double width = composition.sizeAtProportionalScale(
					dividerScale, referenceGuiScale()).width;

			reference = new LayoutBox.Size(width, nominal.height);
		}
	}

	@Override
	protected LayoutBox.Size referenceContentSize() {
		return reference;
	}

	@Override
	public Rectangle2D.Double logDividerBounds() {
		Rectangle2D.Double field = bounds(FIELD);

		return new Rectangle2D.Double(
				field.getCenterX() - LOG_DIVIDER_WIDTH / 2.0,
				field.getMaxY() - LOG_DIVIDER_HEIGHT / 2.0,
				LOG_DIVIDER_WIDTH,
				LOG_DIVIDER_HEIGHT);
	}

	@Override
	public DividerAdjustment dividerAdjustment(Dimension contentSize,
			int dividerY, int maximumViewportWidth) {

		resize(contentSize);

		Rectangle2D.Double field = bounds(FIELD);
		LayoutBox.Size pitch = referenceSize(FIELD);

		double targetPitchHeight = dividerY - field.y;
		double currentPitchHeight = field.height;

		if (targetPitchHeight == currentPitchHeight) {
			return null;
		}

		double viewportScale = viewportScale();
		double aspectRatio = pitch.width / pitch.height;
		double referenceRails = referenceRailWidth();
		double reservedRails = railWidth() * runtimeGuiScale();

		double maximumPitchHeight = manualPitchHeightLimit(
				compositionBounds().height, runtimeGuiScale());

		int minimumWidth = (int) Math.ceil(
				(pitch.width * MINIMUM_DIVIDER_SCALE + referenceRails)
						* viewportScale);

		int maximumWidth = Math.min(maximumViewportWidth,
				(int) Math.floor(
						maximumPitchHeight * aspectRatio + reservedRails));

		if (minimumWidth > maximumWidth) {
			return null;
		}

		int requestedWidth = (int) Math.ceil(
				targetPitchHeight * aspectRatio + reservedRails);

		int allocatedWidth = Math.max(minimumWidth,
				Math.min(maximumWidth, requestedWidth));

		double currentWidth = field.width + reservedRails;

		if ((targetPitchHeight > currentPitchHeight && allocatedWidth <= currentWidth)
				|| (targetPitchHeight < currentPitchHeight && allocatedWidth >= currentWidth)) {
			return null;
		}

		double dividerScale = (allocatedWidth / viewportScale - referenceRails) / pitch.width;

		int viewportWidth = allocatedWidth;
		double currentAllocatedWidth = reference.width * viewportScale;

		if (contentSize.width > currentAllocatedWidth + 1) {
			viewportWidth = Math.min(maximumViewportWidth,
					Math.max(viewportWidth, contentSize.width));
		}

		LayoutAreas layout = forSettings(settings.withDividerScale(dividerScale));

		return new DividerAdjustment(layout, viewportWidth);
	}

	private double manualPitchHeightLimit(double height, double guiScale) {
		double scoreHeight = referenceSize(SCORE).height * guiScale;

		double minimumTextHeight = Math.max(
				referenceSize(LOG).height,
				referenceSize(CHAT).height)
				* guiScale * MIN_LOG_HEIGHT_SCALE;

		return height - scoreHeight - minimumTextHeight - 2 * PANEL_BORDER;
	}

	private double railWidth() {
		return referenceSize(HOME_SIDEBAR).width
				+ referenceSize(AWAY_SIDEBAR).width;
	}

	private double referenceGuiScale() {
		if (settings.isPreservePitchSize()) {
			return settings.getGuiScale();
		}

		return 1;
	}

	private double referenceRailWidth() {
		return railWidth() * referenceGuiScale();
	}
}