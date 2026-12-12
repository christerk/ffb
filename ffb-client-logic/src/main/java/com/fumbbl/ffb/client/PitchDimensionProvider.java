package com.fumbbl.ffb.client;

public class PitchDimensionProvider extends DimensionProvider {

	private final PitchViewport pitchViewport;

	public PitchDimensionProvider(PitchViewport pitchViewport) {
		super(RenderContext.ON_PITCH);
		this.pitchViewport = pitchViewport;
	}

	@Override
	public ClientLayout getLayout() {
		return pitchViewport.getLayout();
	}

	@Override
	public double effectiveScale() {
		return pitchViewport.effectiveScale();
	}
}
