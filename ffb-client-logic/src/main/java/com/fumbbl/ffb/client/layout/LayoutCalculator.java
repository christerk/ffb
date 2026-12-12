package com.fumbbl.ffb.client.layout;

import java.awt.geom.Rectangle2D;
import java.util.function.Consumer;
import java.util.function.Function;

public final class LayoutCalculator {

	public static final class Size {

		public final double width;
		public final double height;

		Size(double width, double height) {
			this.width = width;
			this.height = height;
		}
	}

	private final Size referenceSize;
	private final LayoutCalculator[] children;
	private final LayoutCalculator fittedChild;

	private final boolean horizontal;
	private final boolean proportional;

	private final Rectangle2D.Double bounds = new Rectangle2D.Double();

	private Size minimumSize;
	private Size requiredSize;

	private boolean fillWidth;
	private boolean fillHeight;

	private LayoutCalculator(Size referenceSize, boolean proportional,
			boolean horizontal, LayoutCalculator... children) {

		this.proportional = proportional;
		this.horizontal = horizontal;
		this.children = children;

		this.referenceSize = referenceSize != null
				? referenceSize
				: combinedSize(child -> child.referenceSize);

		minimumSize = proportional
				? new Size(0, 0)
				: this.referenceSize;

		LayoutCalculator fitted = null;

		for (LayoutCalculator child : children) {
			if (child.proportional || child.fittedChild != null) {
				fitted = child;
			}
		}

		fittedChild = fitted;
	}

	public static LayoutCalculator rectangle(double width, double height) {
		return new LayoutCalculator(new Size(width, height), false, false);
	}

	public static LayoutCalculator proportional(double width, double height) {
		return new LayoutCalculator(new Size(width, height), true, false);
	}

	public static LayoutCalculator row(LayoutCalculator... children) {
		return new LayoutCalculator(null, false, true, children);
	}

	public static LayoutCalculator column(LayoutCalculator... children) {
		return new LayoutCalculator(null, false, false, children);
	}

	public LayoutCalculator fillWidth() {
		applyToRectangles(box -> box.fillWidth = true);
		return this;
	}

	public LayoutCalculator fillHeight() {
		applyToRectangles(box -> box.fillHeight = true);
		return this;
	}

	public LayoutCalculator shrinkWidth() {
		applyToRectangles(box -> box.minimumSize = new Size(0, box.minimumSize.height));
		return this;
	}

	public LayoutCalculator shrinkHeight() {
		return shrinkHeightTo(0);
	}

	public LayoutCalculator shrinkHeightTo(double fraction) {
		applyToRectangles(box -> box.minimumSize = new Size(
				box.minimumSize.width,
				box.referenceSize.height * fraction));
		return this;
	}

	private boolean canExpand(boolean width) {
		if (children.length == 0) {
			return width ? fillWidth : fillHeight;
		}

		if (horizontal != width && fittedChild != null) {
			return fittedChild.canExpand(width);
		}

		for (LayoutCalculator child : children) {
			if (child.canExpand(width)) {
				return true;
			}
		}

		return false;
	}

	public Size referenceSize() {
		return referenceSize;
	}

	public Rectangle2D.Double bounds() {
		return new Rectangle2D.Double(bounds.x, bounds.y, bounds.width, bounds.height);
	}

	public Size sizeAtHeight(double height, double guiScale) {
		resolveSize(Double.POSITIVE_INFINITY, height, guiScale);

		return new Size(requiredSize.width, canExpand(false) ? height : requiredSize.height);
	}

	double fitWidth(double widthLimit, double heightLimit, double guiScale,
			double preferredScale, double minimumScale) {
		prepare(guiScale, minimumScale);
		if (requiredSize.width > widthLimit || requiredSize.height > heightLimit) {
			return 0;
		}

		fit(widthLimit, heightLimit, Math.max(preferredScale, minimumScale));
		return Math.min(requiredSize.width, widthLimit);
	}

	private Size combinedSize(Function<LayoutCalculator, Size> dimensions) {

		double width = 0;
		double height = 0;

		for (LayoutCalculator child : children) {
			Size size = dimensions.apply(child);

			if (horizontal) {
				width += size.width;
				height = Math.max(height, size.height);
			} else {
				width = Math.max(width, size.width);
				height += size.height;
			}
		}

		return new Size(width, height);
	}

	public Size sizeAtProportionalScale(double proportionalScale, double guiScale) {

		return prepare(guiScale, proportionalScale);
	}

	private void applyToRectangles(Consumer<LayoutCalculator> action) {
		if (children.length == 0) {
			if (!proportional) {
				action.accept(this);
			}
		} else {
			for (LayoutCalculator child : children) {
				child.applyToRectangles(action);
			}
		}
	}

	private Size prepare(double guiScale, double proportionalScale) {

		if (children.length > 0) {
			requiredSize = combinedSize(child -> child.prepare(guiScale, proportionalScale));
		} else {
			Size size = minimumSize;
			double scale = guiScale;

			if (proportional) {
				size = referenceSize;
				scale = proportionalScale;
			}

			requiredSize = new Size(size.width * scale, size.height * scale);
		}

		return requiredSize;
	}

	private void fit(double width, double height, double maximumScale) {
		if (proportional) {
			double fittedScale = Math.min(width / referenceSize.width, height / referenceSize.height);
			double scale = Math.max(0, Math.min(fittedScale, maximumScale));

			requiredSize = new Size(referenceSize.width * scale, referenceSize.height * scale);

		} else if (fittedChild != null) {
			if (horizontal) {
				fittedChild.fit(width - (requiredSize.width - fittedChild.requiredSize.width), height, maximumScale);
			} else {
				fittedChild.fit(width, height - (requiredSize.height - fittedChild.requiredSize.height), maximumScale);
			}

			requiredSize = combinedSize(child -> child.requiredSize);
		}
	}

	private void resolveSize(double width, double height, double guiScale) {

		prepare(guiScale, 0);

		double compression = 1;

		if (requiredSize.width > width) {
			compression = width / requiredSize.width;
		}

		if (requiredSize.height > height) {
			compression = Math.min(compression, height / requiredSize.height);
		}

		if (compression < 1) {
			prepare(guiScale * compression, 0);
		}

		fit(width, height, Double.POSITIVE_INFINITY);
	}

	public void arrange(double x, double y, double width, double height, double guiScale) {

		resolveSize(width, height, guiScale);

		double occupiedWidth = canExpand(true) ? width : requiredSize.width;
		double occupiedHeight = canExpand(false) ? height : requiredSize.height;

		x += (width - occupiedWidth) / 2;

		place(x, y, occupiedWidth, occupiedHeight);
	}

	private void place(double x, double y, double width, double height) {

		bounds.setRect(x, y, width, height);

		if (children.length == 0) {
			return;
		}

		double extra = Math.max(0, horizontal
				? width - requiredSize.width
				: height - requiredSize.height);

		int flexible = 0;

		for (LayoutCalculator child : children) {
			if (child.canExpand(horizontal)) {
				flexible++;
			}
		}

		for (LayoutCalculator child : children) {
			double w = child.requiredSize.width;
			double h = child.requiredSize.height;
			double share = 0;

			if (child.canExpand(horizontal)) {
				share = extra / flexible;
				extra -= share;
				flexible--;
			}

			if (horizontal) {
				w += share;

				if (child.canExpand(false)) {
					h = height;
				}
			} else {
				h += share;

				if (child.canExpand(true)) {
					w = width;
				}
			}

			child.place(x, y, w, h);

			if (horizontal) {
				x += w;
			} else {
				y += h;
			}
		}
	}
}
