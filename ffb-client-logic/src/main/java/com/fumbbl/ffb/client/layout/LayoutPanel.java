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

	@FunctionalInterface
	interface WidthCalculation {
		double calculate(ClientLayout layout, double guiScale, double pitchFactor);
	}

	private final WidthCalculation widthCalculation;

	protected LayoutPanel(Component component, DimensionProvider provider) {
		referenceSize = component::dimension;

		RenderContext context = provider.getRenderContext();

		widthCalculation = (layout, guiScale, pitchFactor) -> component.dimension(layout).width
				* (context == RenderContext.ON_PITCH ? pitchFactor : guiScale);
	}

	LayoutPanel(Function<ClientLayout, Dimension> referenceSize,
			WidthCalculation widthCalculation) {
		this.referenceSize = referenceSize;
		this.widthCalculation = widthCalculation;
	}

	public Dimension referenceSize(ClientLayout layout) {
		return new Dimension(referenceSize.apply(layout));
	}

	double scaledWidth(ClientLayout layout, double guiScale, double pitchFactor) {
		return widthCalculation.calculate(layout, guiScale, pitchFactor);
	}
}