package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.Rectangle;

final class LandscapeLayout extends LayoutAreas {

	private static final int LOG_DIVIDER_WIDTH = 40;
	private static final int LOG_DIVIDER_HEIGHT = 5;

	private static final double MIN_LOG_HEIGHT_SCALE = 0.25;
	private static final double MINIMUM_DIVIDER_SCALE = 0.5;

	LandscapeLayout(LayoutSettings settings) {
		super(settings);
	}

	@Override
	protected ReferenceSize referenceContentSize() {
		int bottomWidth = Math.max(score.width, log.width + chat.width + LOG_CHAT_GAP + 2 * PANEL_BORDER);

		int bottomHeight = score.height + Math.max(log.height, chat.height) + 2 * PANEL_BORDER;

		double centerWidth = Math.max(pitchSize.width, bottomWidth);

		if (settings.getDividerScale() != null) {
			centerWidth = pitchSize.width * settings.getDividerScale();
		}

		return new ReferenceSize(centerWidth + 2 * sidebar.width,
				Math.max(sidebar.height, pitchSize.height + bottomHeight));
	}

	@Override
	protected ClientLayoutResult arrange(Dimension availableSize, ReferenceSize reference, double viewportScale,
			double guiScale) {

		double allocatedWidth = reference.width * viewportScale;
		double allocatedHeight = reference.height * viewportScale;

		int width = (int) allocatedWidth;
		int height = (int) allocatedHeight;

		if (settings.getDividerScale() != null) {
			width = (int) Math.round(allocatedWidth);
		}

		Rectangle layoutBounds = new Rectangle((availableSize.width - width) / 2, 0, width, height);

		double railWidth = sidebar.width * guiScale;
		double scoreHeight = score.height * guiScale;

		double availableWidth;
		double availableHeight;

		if (settings.getDividerScale() == null) {
			double textHeight = Math.max(log.height, chat.height) * guiScale;
			double borderHeight = 2 * PANEL_BORDER * Math.max(1.0, guiScale);

			availableWidth = layoutBounds.width - 2 * railWidth;
			availableHeight = layoutBounds.height - scoreHeight - textHeight - borderHeight;
		} else {
			double reservedRailWidth = manualRailReservation(viewportScale);

			availableWidth = allocatedWidth - 2 * reservedRailWidth;
			availableHeight = manualPitchHeightLimit(layoutBounds.height, guiScale);
		}

		PitchFit pitch = fitPitch(Math.max(1, availableWidth), Math.max(1, availableHeight));

		// Pitch and sidebars.
		int left = layoutBounds.x + (layoutBounds.width - pitch.width) / 2;
		int sidebarWidth = (int) railWidth;


		System.out.println("GUI: " + guiScale
        + " | Divider: " + settings.getDividerScale()
        + " | Layout: " + layoutBounds.width
        + " | Composition: " + (pitch.width + 2 * sidebarWidth)
        + " | Pitch: " + pitch.width
        + " | Sidebar: " + sidebarWidth);
				
		int bottom = layoutBounds.height;

		Rectangle pitchBounds = new Rectangle(left, 0, pitch.width, pitch.height);
		Rectangle home = new Rectangle(left - sidebarWidth, 0, sidebarWidth, bottom);
		Rectangle away = new Rectangle(left + pitch.width, 0, sidebarWidth, bottom);

		// Score.
		Rectangle scoreBounds = new Rectangle(left, pitch.height, pitch.width, (int) scoreHeight);

		// Divider between the pitch and score.
		int dividerX = left + (pitch.width - LOG_DIVIDER_WIDTH) / 2;
		int dividerY = pitch.height - LOG_DIVIDER_HEIGHT / 2;

		Rectangle dividerBounds = new Rectangle(dividerX, dividerY, LOG_DIVIDER_WIDTH, LOG_DIVIDER_HEIGHT);

		// Log and chat consume the remaining height.
		int textY = scoreBounds.y + scoreBounds.height + PANEL_BORDER;
		int textPanelHeight = bottom - textY - PANEL_BORDER;
		int textWidth = Math.max(0, pitch.width - 2 * PANEL_BORDER - LOG_CHAT_GAP);
		int logWidth = textWidth / 2;

		Rectangle logBounds = new Rectangle(left + PANEL_BORDER, textY, logWidth, textPanelHeight);

		Rectangle chatBounds = new Rectangle(logBounds.x + logWidth + LOG_CHAT_GAP, textY, textWidth - logWidth,
				textPanelHeight);

		return new ClientLayoutResult(
				availableSize,
				layoutBounds,
				viewportScale,
				pitchBounds,
				home,
				homeReserveBox(home, guiScale),
				away,
				scoreBounds,
				logBounds,
				chatBounds,
				dividerBounds,
				pitch.scale,
				guiScale);
	}

	@Override
	public DividerAdjustment dividerAdjustment(ClientLayoutResult current, int targetPitchHeight,
			int maximumViewportWidth) {

		int currentPitchHeight = current.fieldBounds().height;

		if (targetPitchHeight == currentPitchHeight) {
			return null;
		}

		double viewportScale = current.viewportScale();
		double aspectRatio = (double) pitchSize.width / pitchSize.height;
		double referenceRails = 2.0 * sidebar.width;
		double reservedRails = 2 * manualRailReservation(viewportScale);

		double maximumPitchHeight = manualPitchHeightLimit(current.layoutBounds().height, current.runtimeGuiScale());

		int minimumWidth = (int) Math.ceil((pitchSize.width * MINIMUM_DIVIDER_SCALE + referenceRails) * viewportScale);

		int maximumWidth = Math.min(maximumViewportWidth,
				(int) Math.floor(maximumPitchHeight * aspectRatio + reservedRails));

		if (minimumWidth > maximumWidth) {
			return null;
		}

		int requestedWidth = (int) Math.ceil(
				targetPitchHeight * aspectRatio + reservedRails);

		int allocatedWidth = Math.max(minimumWidth, Math.min(maximumWidth, requestedWidth));

		double currentWidth = pitchSize.width * current.pitchScale() + reservedRails;

		if ((targetPitchHeight > currentPitchHeight && allocatedWidth <= currentWidth)
				|| (targetPitchHeight < currentPitchHeight && allocatedWidth >= currentWidth)) {
			return null;
		}

		double dividerScale = (allocatedWidth / viewportScale - referenceRails) / pitchSize.width;

		int viewportWidth = allocatedWidth;

		if (current.contentSize().width > current.layoutBounds().width + 1) {
			viewportWidth = Math.min(maximumViewportWidth, Math.max(viewportWidth, current.contentSize().width));
		}

		return new DividerAdjustment(dividerScale, viewportWidth);
	}

	private double manualPitchHeightLimit(int layoutHeight, double guiScale) {
		double scoreHeight = score.height * guiScale;
		double minimumTextHeight = Math.max(log.height, chat.height) * guiScale * MIN_LOG_HEIGHT_SCALE;

		return layoutHeight - scoreHeight - minimumTextHeight - 2 * PANEL_BORDER;
	}

	private double manualRailReservation(double viewportScale) {
		double scale = viewportScale;

		if (!settings.isPreservePitchSize()) {
			scale *= settings.getGuiScale();
		}

		return sidebar.width * scale;
	}
}