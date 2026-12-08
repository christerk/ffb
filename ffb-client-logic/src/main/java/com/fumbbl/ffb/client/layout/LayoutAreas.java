package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Base class for client layout calculations.
 *
 * Handles common viewport scaling, GUI scaling, pitch fitting and content
 * sizing.
 * Each layout implementation defines its own reference dimensions,
 * component arrangement and resizing constraints.
 */

public abstract class LayoutAreas {

	protected static final int PANEL_BORDER = 1;
	protected static final int LOG_CHAT_GAP = 2;

	private static final double MINIMUM_VIEWPORT_FRACTION = 0.5;

	protected final LayoutSettings settings;

	protected final Dimension sidebar;
	protected final Dimension pitchSize;
	protected final Dimension score;
	protected final Dimension log;
	protected final Dimension chat;

	protected LayoutAreas(LayoutSettings settings) {
		this.settings = settings;

		ClientLayout layout = settings.getLayout();

		sidebar = Component.SIDEBAR.dimension(layout);
		pitchSize = Component.FIELD.dimension(layout);
		score = Component.SCORE_BOARD.dimension(layout);
		log = Component.LOG.dimension(layout);
		chat = Component.CHAT.dimension(layout);
	}

	public static LayoutAreas forSettings(LayoutSettings settings) {
		switch (settings.getLayout()) {
			case LANDSCAPE:
			case WIDE:
				return new LandscapeLayout(settings);

			case PORTRAIT:
				return new PortraitLayout(settings);

			case SQUARE:
				return new SquareLayout(settings);

			default:
				throw new IllegalArgumentException("Unsupported client layout: " + settings.getLayout());
		}
	}

	public ClientLayoutResult calculate(Dimension availableSize) {
		ReferenceSize reference = referenceContentSize();

		double viewportScale = viewportScale(availableSize, reference);
		double guiScale = settings.getGuiScale() * viewportScale;

		return arrange(availableSize, reference, viewportScale, guiScale);
	}

	protected abstract ReferenceSize referenceContentSize();

	protected abstract ClientLayoutResult arrange(Dimension availableSize, ReferenceSize reference, double viewportScale,
			double guiScale);

	public double guiScale(Dimension availableSize) {
		return settings.getGuiScale() * viewportScale(availableSize, referenceContentSize());
	}

	private double viewportScale(Dimension availableSize, ReferenceSize reference) {
		return Math.min(
				availableSize.width / reference.width,
				availableSize.height / reference.height);
	}

	public Dimension minimumContentSize() {
		ReferenceSize reference = referenceContentSize();

		return new Dimension(
				(int) (reference.width * MINIMUM_VIEWPORT_FRACTION),
				(int) (reference.height * MINIMUM_VIEWPORT_FRACTION));
	}

	public Dimension defaultContentSize() {
		ReferenceSize reference = referenceContentSize();

		return new Dimension(
				(int) Math.ceil(reference.width),
				(int) Math.ceil(reference.height));
	}

	protected Rectangle proportionalBounds(Dimension availableSize, ReferenceSize reference, double viewportScale) {

		int width = (int) Math.ceil(reference.width * viewportScale);
		int height = (int) Math.ceil(reference.height * viewportScale);

		int x = (availableSize.width - width) / 2;

		return new Rectangle(x, 0, width, height);
	}

	protected PitchFit fitPitch(double availableWidth, double availableHeight) {
		double scale = Math.min(
				availableWidth / pitchSize.width,
				availableHeight / pitchSize.height);

		return new PitchFit(pitchSize, scale);
	}

	protected Rectangle homeReserveBox(Rectangle home, double guiScale) {
		Dimension reserveBox = Component.BOX.dimension(settings.getLayout());

		return new Rectangle(
				home.x,
				home.y,
				(int) (reserveBox.width * guiScale),
				(int) (reserveBox.height * guiScale));
	}

	public DividerAdjustment dividerAdjustment(ClientLayoutResult current, int targetPitchHeight,
			int maximumViewportWidth) {

		return null;
	}

	public static final class DividerAdjustment {

		private final double dividerScale;
		private final int viewportWidth;

		DividerAdjustment(double dividerScale, int viewportWidth) {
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

	protected static final class PitchFit {
		final int width;
		final int height;
		final double scale;

		PitchFit(Dimension pitch, double scale) {
			this.scale = scale;
			this.width = Math.max(1, (int) (pitch.width * scale));
			this.height = Math.max(1, (int) (pitch.height * scale));
		}
	}

	protected static final class ReferenceSize {
		final double width;
		final double height;

		ReferenceSize(double width, double height) {
			this.width = width;
			this.height = height;
		}
	}

	public LayoutSettings getSettings() {
		return settings;
	}
}