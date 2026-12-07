package com.fumbbl.ffb.client;

import javax.swing.*;
import javax.swing.border.TitledBorder;

import com.fumbbl.ffb.client.ui.swing.ScalableIcon;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;

public abstract class DimensionProvider {

	private final LayoutSettings layoutSettings;
	private final RenderContext renderContext;

	public DimensionProvider(LayoutSettings layoutSettings, RenderContext renderContext) {
		this.layoutSettings = layoutSettings;
		this.renderContext = renderContext;
	}

	public LayoutSettings getLayoutSettings() {
		return layoutSettings;
	}

	public RenderContext getRenderContext() {
		return renderContext;
	}

	public String cacheKey() {
		return renderContext.name() + "_" + Math.round(effectiveScale() * 10000);
	}

	public Dimension dimension(Component component) {
		return scale(unscaledDimension(component));
	}

	public Dimension dimension(Component component, double scale) {
		Dimension dimension = unscaledDimension(component);
		return new Dimension(scale(dimension.width, scale), scale(dimension.height, scale));
	}

	public int heightRoundingRemainder(Component parent, Component... sections) {
		int height = dimension(parent).height;

		for (Component section : sections) {
			height -= dimension(section).height;
		}

		return height;
	}

	public Dimension unscaledDimension(Component component) {
		return component.dimension(layoutSettings.getLayout());
	}

	public boolean isPitchPortrait() {
		return layoutSettings.getLayout().isPortrait();
	}

	public double effectiveScale() {
		switch (renderContext) {
			case ON_PITCH:
				return layoutSettings.effectivePitchScale();
			case DUGOUT:
				return layoutSettings.effectiveDugoutScale();
			default:
				return layoutSettings.getGuiScale();
		}
	}

	public Dimension scale(Dimension dimension) {
		return new Dimension(scale(dimension.width), scale(dimension.height));
	}

	public int scale(int size) {
		return scale(size, effectiveScale());
	}

	private int scale(int size, double scale) {
		return (int) (size * scale);
	}

	public double scale(double size) {
		return (size * effectiveScale());
	}

	public Rectangle scale(Rectangle rectangle) {
		return new Rectangle(scale(rectangle.x), scale(rectangle.y), scale(rectangle.width), scale(rectangle.height));
	}

	public BufferedImage scaleImage(BufferedImage pImage) {
		double effectiveScale = effectiveScale();
		if (effectiveScale == 1.0) {
			return pImage;
		}

		BufferedImage scaledImage = new BufferedImage(scale(pImage.getWidth()), scale(pImage.getHeight()), BufferedImage.TYPE_INT_ARGB);
		AffineTransform at = new AffineTransform();
		at.scale(effectiveScale, effectiveScale);
		AffineTransformOp scaleOp =
			new AffineTransformOp(at, AffineTransformOp.TYPE_BILINEAR);

		try {
			scaledImage = scaleOp.filter(pImage, scaledImage);
		} catch (Exception e) {
			// ignore
		}
		return scaledImage;
	}

	public BufferedImage scaleEmoji(BufferedImage image, Component component) {
		if (image == null || component == null) {
			return null;
		}

		Dimension dim = dimension(component);
		int size = dim.width;

		// I used SCALE_SMOOTH here instead of bilinear scaling because the quality difference was noticeable
		Image scaled = image.getScaledInstance(size, size, Image.SCALE_SMOOTH);

		BufferedImage buffered = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = buffered.createGraphics();
		g2d.drawImage(scaled, 0, 0, null);
		g2d.dispose();

		return buffered;
	}

	public Icon scaleIcon(ImageIcon icon) {
		icon.setImage(icon.getImage().getScaledInstance(scale(icon.getIconWidth()), scale(icon.getIconHeight()), 0));
		return icon;
	}

	public void scaleFont(java.awt.Component component) {
		Font font = component.getFont();
		if (font != null) {
			component.setFont(scaleFont(font));
		}
	}

	public Font scaleFont(Font font) {
		return new Font(font.getFamily(), font.getStyle(), scale(font.getSize()));
	}

	public TitledBorder scaleFont(TitledBorder border) {
		Font font = border.getTitleFont();
		if (font != null) {
			border.setTitleFont(new Font(font.getFamily(), font.getStyle(), scale(font.getSize())));
		}
		return border;
	}

	public Icon rescaleIcon(Icon icon) {
		if (icon instanceof ScalableIcon) {
			return ((ScalableIcon) icon).rescale();
		}
		return icon;
	}

}
