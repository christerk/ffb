package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.client.IconCache;
import com.fumbbl.ffb.client.StyleProvider;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.JLayeredPane;

final class LayoutRoot extends JLayeredPane {

	// The stone texture is stored at 1.5x resolution to preserve detail at higher
	// viewport scales. Convert it to logical size before applying GUI scaling.
	private static final double STONE_SCALE = 2.0 / 3.0;

	private final IconCache iconCache;
	private final StyleProvider styleProvider;

	private Area backgroundArea = new Area();
	private double guiScale;

	LayoutRoot(IconCache iconCache, StyleProvider styleProvider) {
		this.iconCache = iconCache;
		this.styleProvider = styleProvider;
	}

	void setBackgroundArea(Area area, double guiScale) {
		backgroundArea = area;
		this.guiScale = guiScale;
	}

	@Override
	protected void paintComponent(Graphics graphics) {
		super.paintComponent(graphics);

		if (backgroundArea.isEmpty()) {
			return;
		}

		Graphics2D g2d = (Graphics2D) graphics.create();
		g2d.clip(backgroundArea);

		Color background = styleProvider.getFrameBackground();

		if (background != null) {
			g2d.setColor(background);
		} else {
			BufferedImage stone = iconCache.getUnscaledIconByProperty(IIconProperty.BACKGROUND_STONE);

			double scale = guiScale * STONE_SCALE;

			Rectangle2D anchor = new Rectangle2D.Double(0, 0, stone.getWidth() * scale, stone.getHeight() * scale);

			g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2d.setPaint(new TexturePaint(stone, anchor));
		}

		g2d.fillRect(0, 0, getWidth(), getHeight());
		g2d.dispose();
	}

}
