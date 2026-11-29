package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;

import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Arranges the final pitch, sidebar, and information bounds for each layout.
 */
final class LayoutAreas {

	private static final int LOG_CHAT_GAP = 2;
	private static final int PANEL_BORDER = 1;

	final Rectangle pitch;
	final double pitchScale;
	final Rectangle homeRail;
	final Rectangle awayRail;
	final Rectangle score;
	final Rectangle log;
	final Rectangle chat;

	private LayoutAreas(Rectangle pitch, double pitchScale, Rectangle homeRail,
			Rectangle awayRail, Rectangle score, Rectangle log, Rectangle chat) {

		this.pitch = pitch;
		this.pitchScale = pitchScale;
		this.homeRail = homeRail;
		this.awayRail = awayRail;
		this.score = score;
		this.log = log;
		this.chat = chat;
	}

	static LayoutAreas arrange(ClientLayout layout, Dimension content, Dimension referenceSidebar,
			Dimension pitch, Dimension referenceScore, Dimension referenceLog,
			Dimension referenceChat, double guiScale) {

		switch (layout) {
			case LANDSCAPE:
			case WIDE:
				return landscape(content, referenceSidebar, pitch, referenceScore,
						referenceLog, referenceChat, guiScale);
			case PORTRAIT:
				return portrait(content, referenceSidebar, pitch, referenceScore,
						referenceLog, referenceChat, guiScale);
			case SQUARE:
				return square(content, referenceSidebar, pitch, referenceScore,
						referenceLog, referenceChat, guiScale);
			default:
				throw new IllegalArgumentException("Unsupported client layout: " + layout);
		}
	}

	private static LayoutAreas landscape(Dimension content, Dimension sidebar, Dimension pitchSize,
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
		int left = (content.width - pitch.width) / 2;
		int sidebarWidth = (int) railWidth;
		int bottom = pitch.height + (int) informationHeight;

		Rectangle pitchBounds = new Rectangle(left, 0, pitch.width, pitch.height);
		Rectangle home = new Rectangle(left - sidebarWidth, 0, sidebarWidth, bottom);
		Rectangle away = new Rectangle(left + pitch.width, 0, sidebarWidth, bottom);

		// Position score, log and chat.
		Rectangle scoreBounds = new Rectangle(left, pitch.height, pitch.width, (int) scoreHeight);

		int textY = pitch.height + scoreBounds.height + PANEL_BORDER;
		int textPanelHeight = bottom - textY - PANEL_BORDER;
		int textWidth = Math.max(0, pitch.width - 2 * PANEL_BORDER - LOG_CHAT_GAP);
		int logWidth = textWidth / 2;

		Rectangle logBounds = new Rectangle(left + PANEL_BORDER, textY, logWidth, textPanelHeight);
		Rectangle chatBounds = new Rectangle(logBounds.x + logWidth + LOG_CHAT_GAP,
				textY, textWidth - logWidth, textPanelHeight);

		return new LayoutAreas(pitchBounds, pitch.scale, home, away,
				scoreBounds, logBounds, chatBounds);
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

		return new LayoutAreas(pitchBounds, pitch.scale, home, away,
				scoreBounds, logBounds, chatBounds);
	}

	private static LayoutAreas square(Dimension content, Dimension sidebar, Dimension pitchSize,
			Dimension score, Dimension log, Dimension chat, double guiScale) {

		// GUI dimensions before pixel rounding.
		double railWidth = sidebar.width * guiScale;
		double panelWidth = Math.max(score.width, Math.max(log.width, chat.width)) * guiScale;
		double informationWidth = panelWidth + 2 * PANEL_BORDER;

		// Fit the pitch.
		PitchFit pitch = fitPitch(pitchSize,
				Math.max(1, content.width - 2 * railWidth - informationWidth),
				content.height);

		// Position pitch and sidebars.
		int sidebarWidth = (int) railWidth;
		int infoWidth = (int) panelWidth;
		int rowWidth = pitch.width + 2 * sidebarWidth + infoWidth + 2 * PANEL_BORDER;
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

		return new LayoutAreas(pitchBounds, pitch.scale, home, away,
				scoreBounds, logBounds, chatBounds);
	}

	private static PitchFit fitPitch(Dimension pitch, double availableWidth, double availableHeight) {
		double scale = Math.min(availableWidth / pitch.width, availableHeight / pitch.height);
		int width = Math.max(1, (int) (pitch.width * scale));
		int height = Math.max(1, (int) (pitch.height * scale));
		return new PitchFit(width, height, scale);
	}

	static Dimension referenceContentSize(ClientLayout layout, Dimension rail, Dimension pitch, Dimension score,
			Dimension log,
			Dimension chat) {
		switch (layout) {
			case PORTRAIT:
				return portraitReferenceSize(rail, pitch, bottomInfoSize(score, log, chat));
			case SQUARE:
				return squareReferenceSize(rail, pitch, rightInfoSize(score, log, chat));
			case LANDSCAPE:
			case WIDE:
				return landscapeReferenceSize(rail, pitch, bottomInfoSize(score, log, chat));
			default:
				throw new IllegalArgumentException("Unsupported client layout: " + layout);
		}
	}

	private static Dimension landscapeReferenceSize(Dimension rail, Dimension pitch, Dimension infoSize) {
		int centerWidth = Math.max(pitch.width, infoSize.width);
		int centerHeight = pitch.height + infoSize.height;
		return new Dimension(rail.width + centerWidth + rail.width, Math.max(rail.height, centerHeight));
	}

	private static Dimension portraitReferenceSize(Dimension rail, Dimension pitch, Dimension infoSize) {
		int gameWidth = rail.width + pitch.width + rail.width;
		int gameHeight = Math.max(rail.height, pitch.height);
		return new Dimension(Math.max(gameWidth, infoSize.width), gameHeight + infoSize.height);
	}

	private static Dimension squareReferenceSize(Dimension rail, Dimension pitch, Dimension infoSize) {
		int gameWidth = rail.width + pitch.width + rail.width;
		int gameHeight = Math.max(rail.height, pitch.height);
		return new Dimension(gameWidth + infoSize.width, Math.max(gameHeight, infoSize.height));
	}

	private static Dimension bottomInfoSize(Dimension score, Dimension log, Dimension chat) {
		Dimension logChat = logChatSize(log, chat);
		return new Dimension(Math.max(score.width, logChat.width), score.height + logChat.height);
	}

	private static Dimension rightInfoSize(Dimension score, Dimension log, Dimension chat) {
		return new Dimension(Math.max(log.width, Math.max(score.width, chat.width)) + (2 * PANEL_BORDER),
				log.height + score.height + chat.height + (2 * PANEL_BORDER));
	}

	private static Dimension logChatSize(Dimension log, Dimension chat) {
		return new Dimension(log.width + LOG_CHAT_GAP + chat.width + (2 * PANEL_BORDER),
				Math.max(log.height, chat.height) + (2 * PANEL_BORDER));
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
}
