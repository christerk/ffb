package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import java.awt.Font;

public class JProgressBar extends javax.swing.JProgressBar implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JProgressBar(DimensionProvider dimensionProvider, int min, int max) {
		super(min, max);
		this.dimensionProvider = dimensionProvider;
		referenceFont = getFont();
		setFont(dimensionProvider.scaleFont(referenceFont));
	}

	public Font getReferenceFont() {
		return referenceFont;
	}

	public void setReferenceFont(Font font) {
		referenceFont = font;
		updateScale();
	}

	@Override
	public void updateScale() {
		setFont(dimensionProvider.scaleFont(referenceFont));
	}
}
