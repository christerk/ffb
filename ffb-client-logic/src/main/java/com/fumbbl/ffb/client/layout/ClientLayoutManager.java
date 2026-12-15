package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.LayoutSettings;

import java.awt.Dimension;
import java.awt.geom.Rectangle2D;
import java.util.EnumMap;
import java.util.Map;

public abstract class ClientLayoutManager {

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
	protected LayoutCalculator composition;

	private final Map<Area, LayoutCalculator> boxes = new EnumMap<>(Area.class);

	private Dimension viewportSize;
	private double viewportScale;
	private double dividerOffset;
	private LayoutCalculator.Size arrangedReference;

	protected ClientLayoutManager(LayoutSettings settings) {
		this.settings = settings;
	}

	public static ClientLayoutManager forSettings(LayoutSettings settings) {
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

	protected LayoutCalculator rectangle(Area area) {
		Dimension size = area.component.dimension(settings.getLayout());
		LayoutCalculator box = LayoutCalculator.rectangle(size.width, size.height);
		boxes.put(area, box);
		return box;
	}

	protected LayoutCalculator pitch() {
		Dimension size = Area.FIELD.component.dimension(settings.getLayout());
		LayoutCalculator pitch = LayoutCalculator.proportional(size.width, size.height);
		boxes.put(Area.FIELD, pitch);
		return pitch;
	}

	protected LayoutCalculator.Size referenceSize(Area area) {
		return boxes.get(area).referenceSize();
	}

	protected LayoutCalculator.Size defaultReferenceContentSize() {
		return composition.referenceSize();
	}

	protected LayoutCalculator.Size referenceContentSize() {
		return defaultReferenceContentSize();
	}

	protected boolean isFlexibleResize() {
		return false;
	}

	public void resize(Dimension viewportSize) {
		LayoutCalculator.Size reference = referenceContentSize();
		if (!viewportSize.equals(this.viewportSize)) {
			resize(viewportSize, viewportScale(viewportSize, reference), reference);
		} else if (reference.width != arrangedReference.width || reference.height != arrangedReference.height) {
			resize(viewportSize, viewportScale, reference);
		}
	}

	protected void resize(Dimension viewportSize, double scale) {
		resize(viewportSize, scale, referenceContentSize());
	}

	private void resize(Dimension viewportSize, double scale, LayoutCalculator.Size reference) {
		this.viewportSize = new Dimension(viewportSize);
		viewportScale = scale;
		arrangedReference = reference;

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
			LayoutCalculator.Size reference) {

		return Math.min(
				availableSize.width / reference.width,
				availableSize.height / reference.height);
	}

	public double guiScale(Dimension availableSize) {
		return settings.getGuiScale() * viewportScale(availableSize, referenceContentSize());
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
		LayoutCalculator.Size reference = referenceContentSize();

		return new Dimension(
				(int) (reference.width * MINIMUM_VIEWPORT_FRACTION),
				(int) (reference.height * MINIMUM_VIEWPORT_FRACTION));
	}

	public Dimension defaultContentSize() {
		LayoutCalculator.Size reference = referenceContentSize();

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

	public double nominalPitchHeight() {
		return referenceSize(Area.FIELD).height * viewportScale;
	}

	public double widthForPitchHeight(double requestedHeight, double minimumHeight, int contentWidthLimit) {
		if (viewportScale <= 0) {
			return 0;
		}

		double referenceHeight = referenceSize(Area.FIELD).height;
		return composition.fitWidth(contentWidthLimit, allocatedBounds.height, runtimeGuiScale(),
				requestedHeight / referenceHeight, minimumHeight / referenceHeight);
	}

	public CommonProperty getDividerOffsetProperty() {
		return null;
	}

	public double getDividerOffset() {
		return dividerOffset;
	}

	public void setDividerOffset(double offset) {
		dividerOffset = offset;
	}

	public void rememberContentWidth(double fittedWidth) {
		dividerOffset = fittedWidth / viewportScale - defaultReferenceContentSize().width;
	}

	public int prepareGuiScaleChange(ClientLayoutManager previous, Dimension viewport) {
		return viewport.width;
	}

	public LayoutSettings getSettings() {
		return settings;
	}
}
