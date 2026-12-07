package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.Icon;
import javax.swing.SwingConstants;
import java.awt.Font;

public class JMenuItem extends javax.swing.JMenuItem implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JMenuItem(DimensionProvider dimensionProvider, String name) {
		super(name);
		this.dimensionProvider = dimensionProvider;
		setup();
	}

	public JMenuItem(DimensionProvider dimensionProvider, String text, int mnemonic) {
		super(text, mnemonic);
		this.dimensionProvider = dimensionProvider;
		setup();
	}

	public JMenuItem(DimensionProvider dimensionProvider, String text, Icon icon) {
		super(text, icon);
		this.dimensionProvider = dimensionProvider;
		setup();
	}

	private void setup() {
		referenceFont = getFont();
		setFont(dimensionProvider.scaleFont(referenceFont));
		setHorizontalAlignment(SwingConstants.LEFT);
		setHorizontalTextPosition(SwingConstants.RIGHT);
		setIconTextGap(4);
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
