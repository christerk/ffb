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

		LayoutBox log = rectangle(LOG).fillWidth(0);
		LayoutBox chat = rectangle(CHAT).fillWidth(0);

		log.fillHeight(log.referenceSize().height * MIN_LOG_HEIGHT_SCALE);
		chat.fillHeight(chat.referenceSize().height * MIN_LOG_HEIGHT_SCALE);

		composition = row(
				rectangle(HOME_SIDEBAR).fillHeight(0),
				column(
						proportional(FIELD),
						rectangle(SCORE).fillWidth(0),
						row(log, chat).fillWidth().fillHeight()).fillHeight(),
				rectangle(AWAY_SIDEBAR).fillHeight(0)).fillHeight();

		double defaultWidth = composition.sizeAtProportionalScale(1, referenceGuiScale()).width;

		reference = new LayoutBox.Size(
				defaultWidth + settings.getDividerOffset(),
				composition.referenceSize().height);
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
	public int prepareGuiScaleChange(LayoutAreas previous, Dimension viewport) {
		previous.resize(viewport);

		double scale = previous.viewportScale();

		resize(viewport, scale);

		if (!settings.isPreservePitchSize()) {
			return viewport.width;
		}

		if (viewportScale(viewport, previous.referenceContentSize()) == viewportScale(viewport, reference)) {
			return viewport.width;
		}

		return (int) Math.ceil(reference.width * scale);
	}

	@Override
	public DividerAdjustment dividerAdjustment(Dimension contentSize,
			int dividerY, int maximumViewportWidth) {

		resize(contentSize);

		double scale = viewportScale();
		double guiScale = runtimeGuiScale();

		double pitchScale = (dividerY - bounds(FIELD).y)
				/ referenceSize(FIELD).height;

		double requestedWidth = composition.sizeAtProportionalScale(
				pitchScale, guiScale).width;

		double minimumWidth = composition.sizeAtProportionalScale(
				MINIMUM_DIVIDER_SCALE * scale, guiScale).width;

		double maximumWidth = Math.min(maximumViewportWidth,
				composition.sizeAtHeight(
						composition.bounds().height, guiScale).width);

		if (minimumWidth > maximumWidth) {
			return null;
		}

		double width = Math.max(minimumWidth,
				Math.min(maximumWidth, requestedWidth));

		double defaultWidth = reference.width - settings.getDividerOffset();
		double dividerOffset = width / scale - defaultWidth;

		LayoutAreas layout = forSettings(settings.withDividerOffset(dividerOffset));

		layout.resize(contentSize, scale);

		return new DividerAdjustment(layout, (int) Math.ceil(width));
	}

	private double referenceGuiScale() {
		if (settings.isPreservePitchSize()) {
			return settings.getGuiScale();
		}

		return 1;
	}

}