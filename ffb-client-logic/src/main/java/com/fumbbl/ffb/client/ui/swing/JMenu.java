package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.ImageIcon;
import java.awt.Font;

public class JMenu extends javax.swing.JMenu implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JMenu(DimensionProvider dimensionProvider, CommonProperty name) {
		this(dimensionProvider, name.getValue());
	}

	public JMenu(DimensionProvider dimensionProvider, String name) {
		this(dimensionProvider, name, null);
	}

	public JMenu(DimensionProvider dimensionProvider, String name, ImageIcon icon) {
		super(name);
		this.dimensionProvider = dimensionProvider;
		if (icon != null) {
			setIcon(dimensionProvider.scaleIcon(icon));
		}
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
