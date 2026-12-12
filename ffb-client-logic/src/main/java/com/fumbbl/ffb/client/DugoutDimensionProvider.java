package com.fumbbl.ffb.client;

public class DugoutDimensionProvider extends DimensionProvider {

	private final UiDimensionProvider uiDimensionProvider;

	public DugoutDimensionProvider(UiDimensionProvider uiDimensionProvider) {
		super(RenderContext.DUGOUT);
		this.uiDimensionProvider = uiDimensionProvider;
	}

	@Override
	public ClientLayout getLayout() {
		return uiDimensionProvider.getLayout();
	}

	@Override
	public double effectiveScale() {
		return uiDimensionProvider.effectiveScale() * getLayout().getDugoutScale();
	}
}
