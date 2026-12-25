package com.fumbbl.ffb.client;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.ui.BoxComponent;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

/**
 * Owns box slot geometry and reserve coordinate conversion.
 * Rendering and interaction share the same fractional grid.
 */
public class BoxViewport {

	private Rectangle viewportBounds = new Rectangle();
	private double squareSize;
	private int titleHeight;

	public void configure(ClientLayout layout, double scale, int titleHeight) {
		this.squareSize = Component.BOX_SQUARE.dimension(layout).width * scale;
		this.titleHeight = titleHeight;
	}

	public void setViewportBounds(Rectangle bounds) {
		viewportBounds = new Rectangle(bounds);
	}

	public Rectangle2D localTitle(double sectionOrigin, int width) {
		return new Rectangle2D.Double(0, sectionOrigin, width, titleHeight);
	}

	public Rectangle2D localSquare(int slot, double sectionOrigin) {
		int column = slot % BoxComponent.COLUMNS;
		int row = slot / BoxComponent.COLUMNS;

		return new Rectangle2D.Double(
				column * squareSize,
				sectionOrigin + titleHeight + row * squareSize,
				squareSize, squareSize);
	}

	public double sectionHeight(int slotCount) {
		int rows = (slotCount + BoxComponent.COLUMNS - 1) / BoxComponent.COLUMNS;

		return titleHeight + rows * squareSize;
	}

	public Rectangle pixelBounds(Rectangle2D square) {
		int left = (int) Math.ceil(square.getMinX() - 0.5);
		int top = (int) Math.ceil(square.getMinY() - 0.5);
		int right = (int) Math.ceil(square.getMaxX() - 0.5);
		int bottom = (int) Math.ceil(square.getMaxY() - 0.5);

		return new Rectangle(left, top, right - left, bottom - top);
	}

	public FieldCoordinate screenToReserve(Point screenPoint) {
		if (!viewportBounds.contains(screenPoint)) {
			return null;
		}

		double x = screenPoint.x - viewportBounds.x + 0.5;
		double y = screenPoint.y - viewportBounds.y - titleHeight + 0.5;

		int column = squareIndex(x);
		int row = squareIndex(y);

		if (column < 0 || column >= BoxComponent.COLUMNS || row < 0) {
			return null;
		}

		int slot = row * BoxComponent.COLUMNS + column;

		if (slot >= BoxComponent.MAX_BOX_ELEMENTS) {
			return null;
		}

		return new FieldCoordinate(FieldCoordinate.RSV_HOME_X, slot);
	}

	private int squareIndex(double position) {
		double index = position / squareSize;
		double boundary = Math.rint(index);
		return (int) Math.floor(Math.abs(index - boundary) < 1e-12 ? boundary : index);
	}
}