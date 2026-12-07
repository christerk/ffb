package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.Icon;
import java.awt.Font;

public class JRadioButton extends javax.swing.JRadioButton implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JRadioButton(DimensionProvider dimensionProvider, String name) {
		super(name);
		this.dimensionProvider = dimensionProvider;
		referenceFont = getFont();
		setFont(dimensionProvider.scaleFont(referenceFont));
	}

	public JRadioButton(DimensionProvider dimensionProvider, String text, Icon icon) {
		super(text, icon);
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
