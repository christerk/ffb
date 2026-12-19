package com.fumbbl.ffb.client;

public class UiDimensionProvider extends DimensionProvider {

	private ClientLayout layout;
	private double runtimeGuiScale;

	public UiDimensionProvider(ClientLayout layout, double scale) {
		super(RenderContext.UI);
		configure(layout, scale);
	}

	public void configure(ClientLayout layout, double scale) {
		this.layout = layout;
		this.runtimeGuiScale = scale;
	}

	@Override
	public ClientLayout getLayout() {
		return layout;
	}

	@Override
	public double effectiveScale() {
		return runtimeGuiScale;
	}
}
