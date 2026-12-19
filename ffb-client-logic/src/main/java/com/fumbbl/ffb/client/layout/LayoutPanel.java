package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.RenderContext;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.util.function.Function;

public class LayoutPanel extends JPanel {

	private final Function<ClientLayout, Dimension> referenceSize;

	protected LayoutPanel(Component component) {
		this(component::dimension);
	}

	LayoutPanel(Function<ClientLayout, Dimension> referenceSize) {
		this.referenceSize = referenceSize;
	}

	public Dimension referenceSize(ClientLayout layout) {
		return new Dimension(referenceSize.apply(layout));
	}

}