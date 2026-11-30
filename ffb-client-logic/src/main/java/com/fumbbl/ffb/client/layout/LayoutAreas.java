package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Arranges the final pitch, sidebar, and information bounds for each layout.
 */
final class LayoutAreas {

	private static final int LOG_CHAT_GAP = 2;
	private static final int PANEL_BORDER = 1;
	private static final int LOG_DIVIDER_WIDTH = 40;
	private static final int LOG_DIVIDER_HEIGHT = 5;
	private static final double MIN_LOG_HEIGHT_SCALE = 0.25;

	final Rectangle pitch;
	final double pitchScale;
	final Rectangle homeRail;
	final Rectangle awayRail;
	final Rectangle score;
	final Rectangle log;
	final Rectangle chat;
	final Rectangle logDivider;

	private LayoutAreas(Rectangle pitch, double pitchScale, Rectangle homeRail,
			Rectangle awayRail, Rectangle score, Rectangle log, Rectangle chat,
			Rectangle logDivider) {

		this.pitch = pitch;
		this.pitchScale = pitchScale;
		this.homeRail = homeRail;
		this.awayRail = awayRail;
		this.score = score;
		this.log = log;
		this.chat = chat;
		this.logDivider = logDivider;
	}

	static LayoutAreas arrange(LayoutSettings settings,
			Rectangle layoutBounds, double allocatedWidth,
			Dimension sidebar, Dimension pitch, Dimension score,
			Dimension log, Dimension chat,
			double guiScale, double viewportScale) {

		switch (settings.getLayout()) {
			case LANDSCAPE:
			case WIDE:
				return landscape(settings, layoutBounds, allocatedWidth,
						sidebar, pitch, score, log, chat,
						guiScale, viewportScale);

			case PORTRAIT:
				return portrait(layoutBounds.getSize(), sidebar, pitch,
						score, log, chat, guiScale);

			case SQUARE:
				return square(layoutBounds.getSize(), sidebar, pitch,
						score, log, chat, guiScale);

			default:
				throw new IllegalArgumentException(
						"Unsupported client layout: " + settings.getLayout());
		}
	}

	private static LayoutAreas landscape(LayoutSettings settings, Rectangle layoutBounds, double allocatedWidth,
			Dimension sidebar, Dimension pitchSize, Dimension score, Dimension log, Dimension chat, double guiScale,
			double viewportScale) {

		// Actual GUI dimensions.
		double railWidth = sidebar.width * guiScale;
		double scoreHeight = score.height * guiScale;

		// Available pitch dimensions.
		double availableWidth;
		double availableHeight;

		if (settings.getDividerScale() == null) {
			double textHeight = Math.max(log.height, chat.height) * guiScale;
			double borderHeight = 2 * PANEL_BORDER * Math.max(1.0, guiScale);
			double informationHeight = scoreHeight + textHeight + borderHeight;

			availableWidth = layoutBounds.width - 2 * railWidth;
			availableHeight = layoutBounds.height - informationHeight;
		} else {
			double reservedRailWidth = manualRailReservation(settings, sidebar, guiScale, viewportScale);

			availableWidth = allocatedWidth - 2 * reservedRailWidth;
			availableHeight = manualPitchHeightLimit(layoutBounds.height, score, log, chat, guiScale);
		}

		PitchFit pitch = fitPitch(pitchSize, Math.max(1, availableWidth), Math.max(1, availableHeight));

		// Pitch and sidebars.
		int left = layoutBounds.x + (layoutBounds.width - pitch.width) / 2;
		int sidebarWidth = (int) railWidth;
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

		return new LayoutAreas(pitchBounds, pitch.scale, home, away, scoreBounds, logBounds, chatBounds, dividerBounds);
	}

	private static LayoutAreas portrait(Dimension content, Dimension sidebar, Dimension pitchSize,
			Dimension score, Dimension log, Dimension chat, double guiScale) {

		// GUI dimensions before pixel rounding.
		double railWidth = sidebar.width * guiScale;
		double scoreHeight = score.height * guiScale;
		double textHeight = Math.max(log.height, chat.height) * guiScale;
		double borderHeight = 2 * PANEL_BORDER * Math.max(1.0, guiScale);
		double informationHeight = scoreHeight + textHeight + borderHeight;

		// Fit the pitch.
		PitchFit pitch = fitPitch(pitchSize,
				Math.max(1, content.width - 2 * railWidth),
				Math.max(1, content.height - informationHeight));

		// Position pitch and sidebars.
		int sidebarWidth = (int) railWidth;
		int rowWidth = pitch.width + 2 * sidebarWidth;
		int rowHeight = Math.max(pitch.height, (int) (sidebar.height * guiScale));
		int left = (content.width - rowWidth) / 2;

		Rectangle home = new Rectangle(left, 0, sidebarWidth, rowHeight);
		Rectangle pitchBounds = new Rectangle(left + sidebarWidth, 0, pitch.width, pitch.height);
		Rectangle away = new Rectangle(pitchBounds.x + pitch.width, 0, sidebarWidth, rowHeight);

		// Position score, log and chat.
		Rectangle scoreBounds = new Rectangle(left, rowHeight, rowWidth, (int) scoreHeight);

		int textY = rowHeight + scoreBounds.height + PANEL_BORDER;
		int textPanelHeight = (int) informationHeight - scoreBounds.height - 2 * PANEL_BORDER;
		int textWidth = Math.max(0, rowWidth - 2 * PANEL_BORDER - LOG_CHAT_GAP);
		int logWidth = textWidth / 2;

		Rectangle logBounds = new Rectangle(left + PANEL_BORDER, textY, logWidth, textPanelHeight);
		Rectangle chatBounds = new Rectangle(logBounds.x + logWidth + LOG_CHAT_GAP,
				textY, textWidth - logWidth, textPanelHeight);

		return new LayoutAreas(pitchBounds, pitch.scale, home, away, scoreBounds, logBounds, chatBounds, new Rectangle());
	}

	private static LayoutAreas square(Dimension content, Dimension sidebar, Dimension pitchSize,
			Dimension score, Dimension log, Dimension chat, double guiScale) {

		// GUI dimensions before pixel rounding.
		double railWidth = sidebar.width * guiScale;
		double informationWidth = (Math.max(score.width, Math.max(log.width, chat.width))
				+ 2 * PANEL_BORDER) * guiScale;

		// Fit the pitch.
		PitchFit pitch = fitPitch(pitchSize,
				Math.max(1, content.width - 2 * railWidth - informationWidth),
				content.height);

		// Position pitch and sidebars.
		int sidebarWidth = (int) railWidth;
		int infoWidth = (int) informationWidth - 2 * PANEL_BORDER;
		int rowWidth = pitch.width + 2 * sidebarWidth + (int) informationWidth;
		int left = (content.width - rowWidth) / 2;

		Rectangle home = new Rectangle(left, 0, sidebarWidth, pitch.height);
		Rectangle pitchBounds = new Rectangle(left + sidebarWidth, 0, pitch.width, pitch.height);
		Rectangle away = new Rectangle(pitchBounds.x + pitch.width, 0, sidebarWidth, pitch.height);

		// Center the score vertically and distribute the remaining height.
		int infoX = away.x + away.width + PANEL_BORDER;
		int scoreHeight = (int) (score.height * guiScale);
		int textHeight = pitch.height - scoreHeight - 2 * PANEL_BORDER;
		int logHeight = textHeight / 2;

		Rectangle logBounds = new Rectangle(infoX, PANEL_BORDER, infoWidth, logHeight);
		Rectangle scoreBounds = new Rectangle(infoX, logBounds.y + logHeight, infoWidth, scoreHeight);
		Rectangle chatBounds = new Rectangle(infoX, scoreBounds.y + scoreHeight,
				infoWidth, textHeight - logHeight);

		return new LayoutAreas(pitchBounds, pitch.scale, home, away, scoreBounds, logBounds, chatBounds, new Rectangle());
	}

	private static PitchFit fitPitch(Dimension pitch, double availableWidth, double availableHeight) {
		double scale = Math.min(availableWidth / pitch.width, availableHeight / pitch.height);
		int width = Math.max(1, (int) (pitch.width * scale));
		int height = Math.max(1, (int) (pitch.height * scale));
		return new PitchFit(width, height, scale);
	}

	static ReferenceSize referenceContentSize(LayoutSettings settings,
			Dimension rail, Dimension pitch, Dimension score,
			Dimension log, Dimension chat) {

		int gameWidth = pitch.width + 2 * rail.width;
		int gameHeight = Math.max(pitch.height, rail.height);

		int bottomWidth = Math.max(score.width,
				log.width + chat.width + LOG_CHAT_GAP + 2 * PANEL_BORDER);

		int bottomHeight = score.height + Math.max(log.height, chat.height)
				+ 2 * PANEL_BORDER;

		switch (settings.getLayout()) {
			case LANDSCAPE:
			case WIDE:
				double centerWidth = Math.max(pitch.width, bottomWidth);

				if (settings.getDividerScale() != null) {
					centerWidth = pitch.width * settings.getDividerScale();
				}

				return new ReferenceSize(
						centerWidth + 2 * rail.width,
						Math.max(rail.height, pitch.height + bottomHeight));

			case PORTRAIT:
				return new ReferenceSize(
						Math.max(gameWidth, bottomWidth),
						gameHeight + bottomHeight);

			case SQUARE:
				int rightWidth = Math.max(score.width,
						Math.max(log.width, chat.width)) + 2 * PANEL_BORDER;

				int rightHeight = score.height + log.height + chat.height
						+ 2 * PANEL_BORDER;

				return new ReferenceSize(
						gameWidth + rightWidth,
						Math.max(gameHeight, rightHeight));

			default:
				throw new IllegalArgumentException(
						"Unsupported client layout: " + settings.getLayout());
		}
	}

	static double manualRailReservation(LayoutSettings settings,
			Dimension sidebar, double guiScale, double viewportScale) {

		if (settings.isPreservePitchSize()) {
			return sidebar.width * viewportScale;
		}

		return sidebar.width * guiScale;
	}

	static double manualPitchHeightLimit(int layoutHeight,
			Dimension score, Dimension log, Dimension chat, double guiScale) {

		double scoreHeight = score.height * guiScale;
		double minimumTextHeight = Math.max(log.height, chat.height)
				* guiScale * MIN_LOG_HEIGHT_SCALE;

		return layoutHeight - scoreHeight
				- minimumTextHeight - 2 * PANEL_BORDER;
	}

	private static final class PitchFit {
		private final int width;
		private final int height;
		private final double scale;

		private PitchFit(int width, int height, double scale) {
			this.width = width;
			this.height = height;
			this.scale = scale;
		}
	}

	static final class ReferenceSize {
		final double width;
		final double height;

		ReferenceSize(double width, double height) {
			this.width = width;
			this.height = height;
		}
	}
}
