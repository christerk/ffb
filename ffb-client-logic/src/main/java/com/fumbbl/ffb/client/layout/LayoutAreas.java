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

	private LayoutAreas(PitchFit pitch, Rectangle homeRail, Rectangle awayRail, InformationBounds information) {
		this.pitch = pitch.bounds;
		this.pitchScale = pitch.scale;
		this.homeRail = homeRail;
		this.awayRail = awayRail;
		this.score = information.score;
		this.log = information.log;
		this.chat = information.chat;
	}

	static LayoutAreas arrange(ClientLayout layout, Dimension content, Dimension sidebar, Dimension pitch,
		Dimension score, Dimension log, Dimension chat) {
		switch (layout) {
			case PORTRAIT:
				return portrait(content, sidebar, pitch, score, log, chat);
			case SQUARE:
				return square(content, sidebar.width, pitch, score, log, chat);
			case LANDSCAPE:
			case WIDE:
				return landscape(content, sidebar.width, pitch, score, log, chat);
			default:
				throw new IllegalArgumentException("Unsupported client layout: " + layout);
		}
	}

	private static LayoutAreas landscape(Dimension content, int railWidth, Dimension pitchSize, Dimension score,
		Dimension log, Dimension chat) {
		Dimension informationSize = bottomInfoSize(score, log, chat);
		int centerWidth = Math.max(1, content.width - 2 * railWidth);
		int pitchHeight = Math.max(1, content.height - informationSize.height);
		Rectangle centerColumn = new Rectangle(railWidth, 0, centerWidth, pitchHeight);
		PitchFit pitch = fitPitch(centerColumn, pitchSize);

		// The rails also have to clear the panels below the pitch.
		int panelsLeft = centeredX(centerColumn, informationSize.width);
		int leftEdge = Math.max(railWidth, Math.min(pitch.bounds.x, panelsLeft));
		int rightEdge = Math.min(content.width - railWidth,
			Math.max(pitch.bounds.x + pitch.bounds.width, panelsLeft + informationSize.width));
		Rectangle home = new Rectangle(leftEdge - railWidth, 0, railWidth, content.height);
		Rectangle away = new Rectangle(rightEdge, 0, railWidth, content.height);

		Rectangle information = new Rectangle(centerColumn.x, pitch.bounds.height, centerWidth, informationSize.height);
		return new LayoutAreas(pitch, home, away, bottomPanels(information, score, log, chat));
	}

	private static LayoutAreas portrait(Dimension content, Dimension sidebar, Dimension pitchSize, Dimension score,
		Dimension log, Dimension chat) {
		int informationHeight = bottomInfoSize(score, log, chat).height;
		int pitchHeight = Math.max(1, content.height - informationHeight);
		Rectangle pitchArea = new Rectangle(sidebar.width, 0, Math.max(1, content.width - 2 * sidebar.width), pitchHeight);
		PitchFit pitch = fitPitch(pitchArea, pitchSize);

		int rowHeight = Math.max(pitch.bounds.height, sidebar.height);
		Rectangle home = new Rectangle(pitch.bounds.x - sidebar.width, 0, sidebar.width, rowHeight);
		Rectangle away = new Rectangle(pitch.bounds.x + pitch.bounds.width, 0, sidebar.width, rowHeight);

		Rectangle information = new Rectangle(0, rowHeight, content.width, informationHeight);
		return new LayoutAreas(pitch, home, away, bottomPanels(information, score, log, chat));
	}

	private static LayoutAreas square(Dimension content, int railWidth, Dimension pitchSize, Dimension score,
		Dimension log, Dimension chat) {
		int informationWidth = rightInfoSize(score, log, chat).width;
		int informationX = content.width - informationWidth;
		int gameWidth = Math.max(1, informationX);
		Rectangle pitchArea = new Rectangle(railWidth, 0, Math.max(1, gameWidth - 2 * railWidth), content.height);
		PitchFit pitch = fitPitch(pitchArea, pitchSize);

		Rectangle home = new Rectangle(pitch.bounds.x - railWidth, 0, railWidth, content.height);
		Rectangle away = new Rectangle(pitch.bounds.x + pitch.bounds.width, 0, railWidth, content.height);

		Rectangle information = new Rectangle(informationX, 0, informationWidth, content.height);
		return new LayoutAreas(pitch, home, away, rightPanels(information, score, log, chat));
	}

	private static PitchFit fitPitch(Rectangle available, Dimension pitch) {
		double scale = Math.min((double) available.width / pitch.width, (double) available.height / pitch.height);
		int width = Math.max(1, (int) (pitch.width * scale));
		int height = Math.max(1, (int) (pitch.height * scale));
		return new PitchFit(new Rectangle(centeredX(available, width), available.y, width, height), scale);
	}

	private static InformationBounds bottomPanels(Rectangle area, Dimension score, Dimension log, Dimension chat) {
		Rectangle scoreBounds = new Rectangle(centeredX(area, score.width), area.y, score.width, score.height);
		int logX = centeredX(area, logChatSize(log, chat).width) + PANEL_BORDER;
		int textY = area.y + score.height + PANEL_BORDER;
		Rectangle logBounds = new Rectangle(logX, textY, log.width, log.height);
		Rectangle chatBounds = new Rectangle(logX + log.width + LOG_CHAT_GAP, textY, chat.width, chat.height);
		return new InformationBounds(scoreBounds, logBounds, chatBounds);
	}

	private static InformationBounds rightPanels(Rectangle area, Dimension score, Dimension log, Dimension chat) {
		int x = area.x + PANEL_BORDER;
		int logY = area.y + PANEL_BORDER;
		int scoreY = logY + log.height;
		Rectangle logBounds = new Rectangle(x, logY, log.width, log.height);
		Rectangle scoreBounds = new Rectangle(x, scoreY, score.width, score.height);
		Rectangle chatBounds = new Rectangle(x, scoreY + score.height, chat.width, chat.height);
		return new InformationBounds(scoreBounds, logBounds, chatBounds);
	}

	private static int centeredX(Rectangle area, int width) {
		return area.x + (area.width - width) / 2;
	}

	static Dimension referenceContentSize(ClientLayout layout, Dimension rail, Dimension pitch, Dimension score, Dimension log,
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
		private final Rectangle bounds;
		private final double scale;

		private PitchFit(Rectangle bounds, double scale) {
			this.bounds = bounds;
			this.scale = scale;
		}
	}

	private static final class InformationBounds {
		private final Rectangle score;
		private final Rectangle log;
		private final Rectangle chat;

		private InformationBounds(Rectangle score, Rectangle log, Rectangle chat) {
			this.score = score;
			this.log = log;
			this.chat = chat;
		}
	}
}
