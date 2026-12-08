package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.Rectangle;

final class SquareLayout extends LayoutAreas {

	private final ReferenceSize reference;

	SquareLayout(LayoutSettings settings) {
		super(settings);

		int gameWidth = pitchSize.width + 2 * sidebar.width;
		int gameHeight = Math.max(pitchSize.height, sidebar.height);

		int rightWidth = Math.max(score.width, Math.max(log.width, chat.width)) + 2 * PANEL_BORDER;

		int rightHeight = score.height + log.height + chat.height + 2 * PANEL_BORDER;

		reference = new ReferenceSize(gameWidth + rightWidth, Math.max(gameHeight, rightHeight));
	}

	@Override
	protected ReferenceSize referenceContentSize() {
		return reference;
	}

	@Override
	protected ClientLayoutResult arrange(Dimension availableSize, ReferenceSize reference, double viewportScale,
			double guiScale) {

		Rectangle layoutBounds;

		if (settings.isFlexibleSquareResize()) {
			layoutBounds = new Rectangle(availableSize);
		} else {
			layoutBounds = proportionalBounds(availableSize, reference, viewportScale);
		}

		// GUI dimensions before pixel rounding.
		double railWidth = sidebar.width * guiScale;
		double informationWidth = (Math.max(score.width, Math.max(log.width, chat.width)) + 2 * PANEL_BORDER) * guiScale;

		// Fit the pitch.
		PitchFit pitch = fitPitch(Math.max(1, layoutBounds.width - 2 * railWidth - informationWidth), layoutBounds.height);

		// Position pitch and sidebars.
		int sidebarWidth = (int) railWidth;
		int left = layoutBounds.x;

		Rectangle home = new Rectangle(left, 0, sidebarWidth, pitch.height);

		Rectangle pitchBounds = new Rectangle(left + sidebarWidth, 0, pitch.width, pitch.height);

		Rectangle away = new Rectangle(pitchBounds.x + pitch.width, 0, sidebarWidth, pitch.height);

		// Information column consumes the remaining width.
		int infoX = away.x + away.width + PANEL_BORDER;
		int infoWidth = layoutBounds.x + layoutBounds.width - infoX - PANEL_BORDER;

		// Center the score vertically and distribute the remaining height.
		int scoreHeight = (int) (score.height * guiScale);
		int textHeight = pitch.height - scoreHeight - 2 * PANEL_BORDER;
		int logHeight = textHeight / 2;

		Rectangle logBounds = new Rectangle(infoX, PANEL_BORDER, infoWidth, logHeight);

		Rectangle scoreBounds = new Rectangle(infoX, logBounds.y + logHeight, infoWidth, scoreHeight);

		Rectangle chatBounds = new Rectangle(infoX, scoreBounds.y + scoreHeight, infoWidth, textHeight - logHeight);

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
				new Rectangle(),
				pitch.scale,
				guiScale);
	}
}