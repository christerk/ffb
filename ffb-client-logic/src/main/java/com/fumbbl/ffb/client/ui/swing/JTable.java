package com.fumbbl.ffb.client.ui.swing;

import com.fumbbl.ffb.client.DimensionProvider;

import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import java.awt.Font;

public class JTable extends javax.swing.JTable implements Scalable {

	private final DimensionProvider dimensionProvider;
	private final Font referenceHeaderFont;
	private Font referenceFont;

	public JTable(DimensionProvider dimensionProvider, TableModel dm) {
		super(dm);
		this.dimensionProvider = dimensionProvider;
		JTableHeader tableHeader = getTableHeader();
		referenceHeaderFont = tableHeader.getFont();
		referenceFont = getFont();
		tableHeader.setFont(dimensionProvider.scaleFont(referenceHeaderFont));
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
		getTableHeader().setFont(dimensionProvider.scaleFont(referenceHeaderFont));
		setFont(dimensionProvider.scaleFont(referenceFont));
	}
}
