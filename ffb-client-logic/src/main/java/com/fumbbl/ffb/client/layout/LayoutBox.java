package com.fumbbl.ffb.client.layout;

import java.awt.geom.Rectangle2D;
import java.util.function.Function;

public final class LayoutBox {

	public static final class Size {

		public final double width;
		public final double height;

		Size(double width, double height) {
			this.width = width;
			this.height = height;
		}
	}

	private final Size referenceSize;
	private final LayoutBox[] children;
	private final LayoutBox fittedChild;

	private final boolean horizontal;
	private final boolean proportional;

	private final Rectangle2D.Double bounds = new Rectangle2D.Double();

	private Size reservation;
	private Size requiredSize;

	private boolean fillWidth;
	private boolean fillHeight;

	private LayoutBox(Size referenceSize, boolean proportional,
			boolean horizontal, LayoutBox... children) {

		this.proportional = proportional;
		this.horizontal = horizontal;
		this.children = children;

		this.referenceSize = referenceSize != null
				? referenceSize
				: combinedSize(child -> child.referenceSize);

		reservation = proportional
				? new Size(0, 0)
				: this.referenceSize;

		LayoutBox fitted = null;

		for (LayoutBox child : children) {
			if (child.proportional || child.fittedChild != null) {
				fitted = child;
			}
		}

		fittedChild = fitted;
	}

	public static LayoutBox rectangle(double width, double height) {
		return new LayoutBox(new Size(width, height), false, false);
	}

	public static LayoutBox proportional(double width, double height) {
		return new LayoutBox(new Size(width, height), true, false);
	}

	public static LayoutBox row(LayoutBox... children) {
		return new LayoutBox(null, false, true, children);
	}

	public static LayoutBox column(LayoutBox... children) {
		return new LayoutBox(null, false, false, children);
	}

	public LayoutBox fillWidth() {
		fillWidth = true;
		return this;
	}

	public LayoutBox fillHeight() {
		fillHeight = true;
		return this;
	}

	public LayoutBox fillWidth(double reservedWidth) {
		reservation = new Size(reservedWidth, reservation.height);
		return fillWidth();
	}

	public LayoutBox fillHeight(double reservedHeight) {
		reservation = new Size(reservation.width, reservedHeight);
		return fillHeight();
	}

	public Size referenceSize() {
		return referenceSize;
	}

	public Rectangle2D.Double bounds() {
		return new Rectangle2D.Double(bounds.x, bounds.y,
				bounds.width, bounds.height);
	}

	public Size sizeAtHeight(double height, double guiScale) {
		resolveSize(Double.POSITIVE_INFINITY, height, guiScale);

		return new Size(
				requiredSize.width,
				fillHeight ? height : requiredSize.height);
	}

	private Size combinedSize(Function<LayoutBox, Size> dimensions) {

		double width = 0;
		double height = 0;

		for (LayoutBox child : children) {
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

	public Size sizeAtProportionalScale(double proportionalScale,
			double guiScale) {

		prepare(guiScale, proportionalScale);

		return requiredSize;
	}

	private void prepare(double guiScale, double proportionalScale) {

		if (proportional) {
			requiredSize = new Size(
					referenceSize.width * proportionalScale,
					referenceSize.height * proportionalScale);

		} else if (children.length == 0) {
			requiredSize = new Size(
					reservation.width * guiScale,
					reservation.height * guiScale);

		} else {
			for (LayoutBox child : children) {
				child.prepare(guiScale, proportionalScale);
			}

			requiredSize = combinedSize(child -> child.requiredSize);
		}
	}

	private void fit(double width, double height) {

		if (proportional) {
			double scale = Math.max(0, Math.min(
					width / referenceSize.width,
					height / referenceSize.height));

			requiredSize = new Size(
					referenceSize.width * scale,
					referenceSize.height * scale);

		} else if (fittedChild != null) {
			double reservedWidth = 0;
			double reservedHeight = 0;

			if (horizontal) {
				reservedWidth = requiredSize.width - fittedChild.requiredSize.width;
			} else {
				reservedHeight = requiredSize.height - fittedChild.requiredSize.height;
			}

			fittedChild.fit(width - reservedWidth, height - reservedHeight);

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
			compression = Math.min(compression,
					height / requiredSize.height);
		}

		if (compression < 1) {
			prepare(guiScale * compression, 0);
		}

		fit(width, height);
	}

	public void arrange(double x, double y) {
		arrange(x, y, referenceSize.width, referenceSize.height);
	}

	public void arrange(double x, double y, double width, double height) {
		arrange(x, y, width, height, 1);
	}

	public void arrange(double x, double y, double width, double height,
			double guiScale) {

		arrange(x, y, width, height, guiScale, false);
	}

	public void arrange(double x, double y, double width, double height,
			double guiScale, boolean centerHorizontally) {

		resolveSize(width, height, guiScale);

		double occupiedWidth = fillWidth ? width : requiredSize.width;
		double occupiedHeight = fillHeight ? height : requiredSize.height;

		if (centerHorizontally) {
			x += (width - occupiedWidth) / 2;
		}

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

		for (LayoutBox child : children) {
			if (horizontal ? child.fillWidth : child.fillHeight) {
				flexible++;
			}
		}

		for (LayoutBox child : children) {
			double w = child.requiredSize.width;
			double h = child.requiredSize.height;
			double share = 0;

			if (horizontal ? child.fillWidth : child.fillHeight) {
				share = extra / flexible;
				extra -= share;
				flexible--;
			}

			if (horizontal) {
				w += share;

				if (child.fillHeight) {
					h = height;
				}
			} else {
				h += share;

				if (child.fillWidth) {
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