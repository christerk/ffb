package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.*;
import java.awt.Font;

public class JButton extends javax.swing.JButton implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JButton(DimensionProvider dimensionProvider, String text) {
		this(dimensionProvider, text, null);
	}

	public JButton(DimensionProvider dimensionProvider) {
		this(dimensionProvider, null, null);
	}

	public JButton(DimensionProvider dimensionProvider, Icon icon) {
		this(dimensionProvider, null, icon);
	}

	public JButton(DimensionProvider dimensionProvider, String text, int mnemonic) {
		this(dimensionProvider, text + " ( " + (char) mnemonic + " )", null);
	}

	private JButton(DimensionProvider dimensionProvider, String text, Icon icon) {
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
		setIcon(dimensionProvider.rescaleIcon(getIcon()));
	}
}