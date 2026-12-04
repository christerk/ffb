package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.ListModel;
import java.awt.Font;

public class JList<T> extends javax.swing.JList<T> implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JList(DimensionProvider dimensionProvider, ListModel<T> dataModel) {
		super(dataModel);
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
