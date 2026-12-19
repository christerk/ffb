package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.Icon;
import javax.swing.SwingConstants;
import java.awt.Font;

public class JLabel extends javax.swing.JLabel implements Scalable {

	private final DimensionProvider dimensionProvider;
	private Font referenceFont;

	public JLabel(DimensionProvider dimensionProvider, String text) {
		this(dimensionProvider, text, null);
	}

	public JLabel(DimensionProvider dimensionProvider) {
		this(dimensionProvider, "", null);
	}

	public JLabel(DimensionProvider dimensionProvider, Icon image) {
		this(dimensionProvider, null, image);
	}

	private JLabel(DimensionProvider dimensionProvider, String text, Icon icon) {
		super(text, icon, SwingConstants.LEFT);
		this.dimensionProvider = dimensionProvider;
		setHorizontalTextPosition(SwingConstants.RIGHT);
		setIconTextGap(4);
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