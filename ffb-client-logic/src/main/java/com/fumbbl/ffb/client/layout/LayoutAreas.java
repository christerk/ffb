package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.geom.Rectangle2D;
import java.util.EnumMap;
import java.util.Map;

public abstract class LayoutAreas {

	private static final double MINIMUM_VIEWPORT_FRACTION = 0.5;

	private Rectangle2D.Double allocatedBounds;

	public enum Area {
		HOME_SIDEBAR(Component.SIDEBAR),
		AWAY_SIDEBAR(Component.SIDEBAR),
		FIELD(Component.FIELD),
		SCORE(Component.SCORE_BOARD),
		LOG(Component.LOG),
		CHAT(Component.CHAT);

		private final Component component;

		Area(Component component) {
			this.component = component;
		}
	}

	protected final LayoutSettings settings;
	protected LayoutBox composition;

	private final Map<Area, LayoutBox> boxes = new EnumMap<>(Area.class);

	private Dimension viewportSize;
	private double viewportScale;

	protected LayoutAreas(LayoutSettings settings) {
		this.settings = settings;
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
				throw new IllegalArgumentException(
						"Unsupported client layout: " + settings.getLayout());
		}
	}

	protected LayoutBox rectangle(Area area) {
		Dimension size = area.component.dimension(settings.getLayout());
		LayoutBox box = LayoutBox.rectangle(size.width, size.height);
		boxes.put(area, box);
		return box;
	}

	protected LayoutBox proportional(Area area) {
		Dimension size = area.component.dimension(settings.getLayout());
		LayoutBox box = LayoutBox.proportional(size.width, size.height);
		boxes.put(area, box);
		return box;
	}

	protected LayoutBox.Size referenceSize(Area area) {
		return boxes.get(area).referenceSize();
	}

	protected LayoutBox.Size referenceContentSize() {
		return composition.referenceSize();
	}

	protected boolean isFlexibleResize() {
		return false;
	}

	public void resize(Dimension viewportSize) {
		if (viewportSize.equals(this.viewportSize)) {
			return;
		}

		resize(viewportSize, viewportScale(viewportSize, referenceContentSize()));
	}

	protected void resize(Dimension viewportSize, double scale) {
		this.viewportSize = new Dimension(viewportSize);
		viewportScale = scale;

		LayoutBox.Size reference = referenceContentSize();

		double width = Math.min(viewportSize.width, reference.width * scale);
		double height = Math.min(viewportSize.height, reference.height * scale);

		if (isFlexibleResize()) {
			width = viewportSize.width;
			height = viewportSize.height;
		}

		allocatedBounds = new Rectangle2D.Double(
				(viewportSize.width - width) / 2, 0, width, height);

		composition.arrange(
				allocatedBounds.x, allocatedBounds.y,
				width, height, runtimeGuiScale());
	}

	protected double viewportScale(Dimension availableSize,
			LayoutBox.Size reference) {

		return Math.min(
				availableSize.width / reference.width,
				availableSize.height / reference.height);
	}

	public double guiScale(Dimension availableSize) {
		return settings.getGuiScale()
				* viewportScale(availableSize, referenceContentSize());
	}

	public double viewportScale() {
		return viewportScale;
	}

	public double runtimeGuiScale() {
		return settings.getGuiScale() * viewportScale;
	}

	public double pitchScale() {
		return bounds(Area.FIELD).width / referenceSize(Area.FIELD).width;
	}

	public Dimension viewportSize() {
		return new Dimension(viewportSize);
	}

	public Rectangle2D.Double bounds(Area area) {
		return boxes.get(area).bounds();
	}

	public Dimension minimumContentSize() {
		LayoutBox.Size reference = referenceContentSize();

		return new Dimension(
				(int) (reference.width * MINIMUM_VIEWPORT_FRACTION),
				(int) (reference.height * MINIMUM_VIEWPORT_FRACTION));
	}

	public Dimension defaultContentSize() {
		LayoutBox.Size reference = referenceContentSize();

		return new Dimension(
				(int) Math.ceil(reference.width),
				(int) Math.ceil(reference.height));
	}

	public Rectangle2D.Double homeReserveBoxBounds() {
		Rectangle2D.Double home = bounds(Area.HOME_SIDEBAR);
		Dimension size = Component.BOX.dimension(settings.getLayout());

		return new Rectangle2D.Double(
				home.x,
				home.y,
				size.width * runtimeGuiScale(),
				size.height * runtimeGuiScale());
	}

	public Rectangle2D.Double allocatedBounds() {
		return allocatedBounds;
	}

	public Rectangle2D.Double logDividerBounds() {
		return new Rectangle2D.Double();
	}

	public int contentWidthForGuiScaleChange(LayoutAreas previous, Dimension viewport) {
		return viewport.width;
	}

	public DividerAdjustment dividerAdjustment(Dimension contentSize,
			int dividerY, int maximumViewportWidth) {

		return null;
	}

	public static final class DividerAdjustment {

		private final LayoutAreas layout;
		private final int viewportWidth;

		DividerAdjustment(LayoutAreas layout, int viewportWidth) {
			this.layout = layout;
			this.viewportWidth = viewportWidth;
		}

		public LayoutAreas layout() {
			return layout;
		}

		public int viewportWidth() {
			return viewportWidth;
		}
	}

	public LayoutSettings getSettings() {
		return settings;
	}
}