package com.fumbbl.ffb.client.ui.swing;

import javax.swing.ImageIcon;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;

public class ScalableIcon extends ImageIcon {

	private final Supplier<BufferedImage> imageSupplier;

	public ScalableIcon(Supplier<BufferedImage> imageSupplier) {
		super(imageSupplier.get());
		this.imageSupplier = imageSupplier;
	}

	public ScalableIcon rescale() {
		return new ScalableIcon(imageSupplier);
	}
}
