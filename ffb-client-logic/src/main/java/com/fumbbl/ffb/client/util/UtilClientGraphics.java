package com.fumbbl.ffb.client.util;

import com.fumbbl.ffb.client.StyleProvider;

import java.awt.AlphaComposite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * @author Kalimar
 */
public class UtilClientGraphics {

	public static void drawShadowedText(Graphics2D pG2d, String pText, int pX, int pY, StyleProvider styleProvider) {
		pG2d.setColor(styleProvider.getFrameShadow());
		pG2d.drawString(pText, pX + 1, pY + 1);
		pG2d.setColor(styleProvider.getFrame());
		pG2d.drawString(pText, pX, pY);
	}

	public static int findCenteredX(Graphics2D pG2d, String pText, int pWidth) {
		FontMetrics metrics = pG2d.getFontMetrics();
		Rectangle2D bounds = metrics.getStringBounds(pText, pG2d);
		return ((pWidth - (int) bounds.getWidth()) / 2);
	}

	public static void clearImage(BufferedImage image) {
		Graphics2D g2d = image.createGraphics();
		g2d.setComposite(AlphaComposite.Clear);
		g2d.fillRect(0, 0, image.getWidth(), image.getHeight());
		g2d.dispose();
	}

}
