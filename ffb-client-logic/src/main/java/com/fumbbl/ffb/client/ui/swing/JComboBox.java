package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import java.awt.Font;

public class JComboBox<T> extends javax.swing.JComboBox<T> implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JComboBox(DimensionProvider dimensionProvider, T[] items) {
		super(items);
		this.dimensionProvider = dimensionProvider;
		referenceFont = getFont();
		setFont(dimensionProvider.scaleFont(referenceFont));
	}

	public JComboBox(DimensionProvider dimensionProvider) {
		super();
		this.dimensionProvider = dimensionProvider;
		referenceFont = getFont();
		setFont(dimensionProvider.scaleFont(referenceFont));
	}

	@Override
	public T getSelectedItem() {
		//noinspection unchecked
		return (T) super.getSelectedItem();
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
