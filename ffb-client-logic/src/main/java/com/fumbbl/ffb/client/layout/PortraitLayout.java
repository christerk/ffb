package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.Rectangle;

final class PortraitLayout extends LayoutAreas {

	private final ReferenceSize reference;

	PortraitLayout(LayoutSettings settings) {
		super(settings);

		double guiPreference = settings.getGuiScale();

		int gameHeight = Math.max(pitchSize.height, sidebar.height);

		int bottomHeight = score.height + Math.max(log.height, chat.height) + 2 * PANEL_BORDER;

		double referenceHeight = gameHeight + bottomHeight;

		double pitchHeight = referenceHeight - bottomHeight * guiPreference;
		double pitchWidth = pitchHeight * pitchSize.width / pitchSize.height;

		double referenceWidth = pitchWidth + 2 * sidebar.width * guiPreference;

		reference = new ReferenceSize(referenceWidth, referenceHeight);
	}

	@Override
	protected ReferenceSize referenceContentSize() {
		return reference;
	}

	@Override
	protected ClientLayoutResult arrange(Dimension availableSize, ReferenceSize reference, double viewportScale,
			double guiScale) {

		Rectangle layoutBounds;

		if (settings.isFlexiblePortraitResize()) {
			layoutBounds = new Rectangle(availableSize);
		} else {
			layoutBounds = proportionalBounds(availableSize, reference, viewportScale);
		}

		// GUI dimensions before pixel rounding.
		double railWidth = sidebar.width * guiScale;
		double scoreHeight = score.height * guiScale;
		double informationHeight = (score.height + Math.max(log.height, chat.height) + 2 * PANEL_BORDER) * guiScale;

		// Fit the pitch.
		PitchFit pitch = fitPitch(
				Math.max(1, layoutBounds.width - 2 * railWidth),
				Math.max(1, layoutBounds.height - informationHeight));

		// Position pitch and sidebars.
		int sidebarWidth = (int) railWidth;
		int rowWidth = pitch.width + 2 * sidebarWidth;
		int rowHeight = pitch.height;
		int left = layoutBounds.x + (layoutBounds.width - rowWidth) / 2;

		Rectangle home = new Rectangle(left, 0, sidebarWidth, rowHeight);
		Rectangle pitchBounds = new Rectangle(left + sidebarWidth, 0, pitch.width, pitch.height);

		Rectangle away = new Rectangle(pitchBounds.x + pitch.width, 0, sidebarWidth, rowHeight);

		// Position score, log and chat.
		Rectangle scoreBounds = new Rectangle(left, rowHeight, rowWidth, (int) scoreHeight);

		int textY = scoreBounds.y + scoreBounds.height + PANEL_BORDER;
		int textPanelHeight = layoutBounds.height - textY - PANEL_BORDER;
		int textWidth = Math.max(0, rowWidth - 2 * PANEL_BORDER - LOG_CHAT_GAP);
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
				new Rectangle(),
				pitch.scale,
				guiScale);
	}
}