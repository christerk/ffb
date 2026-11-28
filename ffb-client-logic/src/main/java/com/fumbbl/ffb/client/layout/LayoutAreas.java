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

	private LayoutAreas(Rectangle pitch, double pitchScale, Rectangle homeRail, Rectangle awayRail,
		InformationBounds information) {
		this.pitch = pitch;
		this.pitchScale = pitchScale;
		this.homeRail = homeRail;
		this.awayRail = awayRail;
		this.score = information.score;
		this.log = information.log;
		this.chat = information.chat;
	}

	static LayoutAreas arrange(ClientLayout layout, Dimension content, Dimension referenceSidebar, Dimension pitch,
		Dimension referenceScore, Dimension referenceLog, Dimension referenceChat, double guiScale) {
		Dimension sidebar = scale(referenceSidebar, guiScale);
		Dimension score = scale(referenceScore, guiScale);
		Dimension log = scale(referenceLog, guiScale);
		Dimension chat = scale(referenceChat, guiScale);
		switch (layout) {
			case PORTRAIT:
				return portrait(content, sidebar, pitch, score, log, chat);
			case SQUARE:
				return square(content, sidebar.width, pitch, score, log, chat);
			case LANDSCAPE:
			case WIDE:
				double reservedRailWidth = referenceSidebar.width * guiScale;
				double reservedPanelHeight = bottomInfoSize(referenceScore, referenceLog, referenceChat).height * guiScale;
				return landscape(content, sidebar.width, pitch, score, log, chat, reservedRailWidth, reservedPanelHeight);
			default:
				throw new IllegalArgumentException("Unsupported client layout: " + layout);
		}
	}

	private static LayoutAreas landscape(Dimension content, int railWidth, Dimension pitchSize, Dimension score,
		Dimension log, Dimension chat, double reservedRailWidth, double reservedPanelHeight) {
		// Reserve space.
		double informationHeight = Math.max(bottomInfoSize(score, log, chat).height, reservedPanelHeight);
		double availableWidth = Math.max(1, content.width - 2 * reservedRailWidth);
		double availableHeight = Math.max(1, content.height - informationHeight);
		PitchFit pitch = fitPitch(pitchSize, availableWidth, availableHeight);

		// Center the pitch. The rails and information panels share its edges.
		int left = (int) (reservedRailWidth + availableWidth / 2 - pitch.width / 2.0);
		int right = left + pitch.width;
		Rectangle pitchBounds = new Rectangle(left, 0, pitch.width, pitch.height);
		Rectangle home = new Rectangle(left - railWidth, 0, railWidth, content.height);
		Rectangle away = new Rectangle(right, 0, railWidth, content.height);

		Rectangle scoreBounds = new Rectangle(left, pitch.height, pitch.width, score.height);
		int textY = pitch.height + score.height + PANEL_BORDER;
		int textWidth = Math.max(0, pitch.width - 2 * PANEL_BORDER - LOG_CHAT_GAP);
		int logWidth = textWidth / 2;
		Rectangle logBounds = new Rectangle(left + PANEL_BORDER, textY, logWidth, log.height);
		Rectangle chatBounds = new Rectangle(logBounds.x + logWidth + LOG_CHAT_GAP, textY, textWidth - logWidth, chat.height);
		return new LayoutAreas(pitchBounds, pitch.scale, home, away, new InformationBounds(scoreBounds, logBounds, chatBounds));
	}

	private static LayoutAreas portrait(Dimension content, Dimension sidebar, Dimension pitchSize, Dimension score,
		Dimension log, Dimension chat) {
		int informationHeight = bottomInfoSize(score, log, chat).height;
		int availableWidth = Math.max(1, content.width - 2 * sidebar.width);
		int availableHeight = Math.max(1, content.height - informationHeight);
		PitchFit pitch = fitPitch(pitchSize, availableWidth, availableHeight);
		int pitchX = sidebar.width + (availableWidth - pitch.width) / 2;
		Rectangle pitchBounds = new Rectangle(pitchX, 0, pitch.width, pitch.height);

		int rowHeight = Math.max(pitch.height, sidebar.height);
		Rectangle home = new Rectangle(pitchX - sidebar.width, 0, sidebar.width, rowHeight);
		Rectangle away = new Rectangle(pitchX + pitch.width, 0, sidebar.width, rowHeight);

		Rectangle information = new Rectangle(0, rowHeight, content.width, informationHeight);
		return new LayoutAreas(pitchBounds, pitch.scale, home, away, bottomPanels(information, score, log, chat));
	}

	private static LayoutAreas square(Dimension content, int railWidth, Dimension pitchSize, Dimension score,
		Dimension log, Dimension chat) {
		int informationWidth = rightInfoSize(score, log, chat).width;
		int informationX = content.width - informationWidth;
		int gameWidth = Math.max(1, informationX);
		int availableWidth = Math.max(1, gameWidth - 2 * railWidth);
		PitchFit pitch = fitPitch(pitchSize, availableWidth, content.height);
		int pitchX = railWidth + (availableWidth - pitch.width) / 2;
		Rectangle pitchBounds = new Rectangle(pitchX, 0, pitch.width, pitch.height);

		Rectangle home = new Rectangle(pitchX - railWidth, 0, railWidth, content.height);
		Rectangle away = new Rectangle(pitchX + pitch.width, 0, railWidth, content.height);

		Rectangle information = new Rectangle(informationX, 0, informationWidth, content.height);
		return new LayoutAreas(pitchBounds, pitch.scale, home, away, rightPanels(information, score, log, chat));
	}

	private static PitchFit fitPitch(Dimension pitch, double availableWidth, double availableHeight) {
		double scale = Math.min(availableWidth / pitch.width, availableHeight / pitch.height);
		int width = Math.max(1, (int) (pitch.width * scale));
		int height = Math.max(1, (int) (pitch.height * scale));
		return new PitchFit(width, height, scale);
	}

	private static Dimension scale(Dimension size, double scale) {
		return new Dimension((int) (size.width * scale), (int) (size.height * scale));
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
		private final int width;
		private final int height;
		private final double scale;

		private PitchFit(int width, int height, double scale) {
			this.width = width;
			this.height = height;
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
