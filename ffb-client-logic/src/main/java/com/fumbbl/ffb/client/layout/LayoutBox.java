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

	private final double gap;
	private final double paddingX;
	private final double paddingY;

	private final Rectangle2D.Double bounds = new Rectangle2D.Double();

	private Size reservation;
	private Size requiredSize;

	private boolean fillWidth;
	private boolean fillHeight;

	private LayoutBox(Size referenceSize, boolean proportional,
			boolean horizontal, double gap, double paddingX, double paddingY,
			LayoutBox... children) {

		this.proportional = proportional;
		this.horizontal = horizontal;
		this.gap = gap;
		this.paddingX = paddingX;
		this.paddingY = paddingY;
		this.children = children;

		this.referenceSize = referenceSize != null
				? referenceSize
				: combinedSize(child -> child.referenceSize, 1);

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
		return new LayoutBox(new Size(width, height),
				false, false, 0, 0, 0);
	}

	public static LayoutBox proportional(double width, double height) {
		return new LayoutBox(new Size(width, height),
				true, false, 0, 0, 0);
	}

	public static LayoutBox row(LayoutBox... children) {
		return row(0, 0, 0, children);
	}

	public static LayoutBox column(LayoutBox... children) {
		return column(0, 0, 0, children);
	}

	public static LayoutBox row(double gap, double paddingX,
			double paddingY, LayoutBox... children) {

		return new LayoutBox(null, false, true,
				gap, paddingX, paddingY, children);
	}

	public static LayoutBox column(double gap, double paddingX,
			double paddingY, LayoutBox... children) {

		return new LayoutBox(null, false, false,
				gap, paddingX, paddingY, children);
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

	private Size combinedSize(Function<LayoutBox, Size> dimensions,
			double spacingScale) {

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

		double spacing = Math.max(0, children.length - 1)
				* gap * spacingScale;

		width += 2 * paddingX * spacingScale
				+ (horizontal ? spacing : 0);

		height += 2 * paddingY * spacingScale
				+ (horizontal ? 0 : spacing);

		return new Size(width, height);
	}

	public Size sizeAtProportionalScale(double proportionalScale,
			double guiScale) {

		prepare(guiScale, 1, proportionalScale);

		return requiredSize;
	}

	private void prepare(double guiScale, double spacingScale,
			double proportionalScale) {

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
				child.prepare(guiScale, spacingScale, proportionalScale);
			}

			requiredSize = combinedSize(
					child -> child.requiredSize, spacingScale);
		}
	}

	private void fit(double width, double height, double compression) {
		if (proportional) {
			double scale = Math.max(0, Math.min(
					width / referenceSize.width,
					height / referenceSize.height));

			requiredSize = new Size(
					referenceSize.width * scale,
					referenceSize.height * scale);

		} else if (fittedChild != null) {
			double reservedWidth = 2 * paddingX * compression;
			double reservedHeight = 2 * paddingY * compression;

			if (horizontal) {
				reservedWidth = requiredSize.width - fittedChild.requiredSize.width;
			} else {
				reservedHeight = requiredSize.height - fittedChild.requiredSize.height;
			}

			fittedChild.fit(width - reservedWidth,
					height - reservedHeight, compression);

			requiredSize = combinedSize(
					child -> child.requiredSize, compression);
		}
	}

	private double resolveSize(double width, double height,
			double guiScale) {

		prepare(guiScale, 1, 0);

		double compression = 1;

		if (requiredSize.width > width) {
			compression = width / requiredSize.width;
		}

		if (requiredSize.height > height) {
			compression = Math.min(compression,
					height / requiredSize.height);
		}

		if (compression < 1) {
			prepare(guiScale * compression, compression, 0);
		}

		fit(width, height, compression);

		return compression;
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

		double compression = resolveSize(width, height, guiScale);

		double occupiedWidth = fillWidth ? width : requiredSize.width;
		double occupiedHeight = fillHeight ? height : requiredSize.height;

		if (centerHorizontally) {
			x += (width - occupiedWidth) / 2;
		}

		place(x, y, occupiedWidth, occupiedHeight, compression);
	}

	private void place(double x, double y, double width, double height,
			double compression) {

		bounds.setRect(x, y, width, height);

		if (children.length == 0) {
			return;
		}

		double padX = paddingX * compression;
		double padY = paddingY * compression;
		double spacing = gap * compression;

		double innerWidth = width - 2 * padX;
		double innerHeight = height - 2 * padY;

		double extra = Math.max(0, horizontal
				? width - requiredSize.width
				: height - requiredSize.height);

		int flexible = 0;

		for (LayoutBox child : children) {
			if (horizontal ? child.fillWidth : child.fillHeight) {
				flexible++;
			}
		}

		x += padX;
		y += padY;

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
					h = innerHeight;
				}
			} else {
				h += share;

				if (child.fillWidth) {
					w = innerWidth;
				}
			}

			child.place(x, y, w, h, compression);

			if (horizontal) {
				x += w + spacing;
			} else {
				y += h + spacing;
			}
		}
	}
}