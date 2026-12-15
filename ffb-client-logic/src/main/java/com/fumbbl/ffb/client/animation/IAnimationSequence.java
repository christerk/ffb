package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.client.layer.FieldLayerRangeRuler;

/**
 * 
 * @author Kalimar
 */
public interface IAnimationSequence {

	public void play(FieldLayerRangeRuler pFieldLayer, IAnimationListener pListener);

	void drawCurrentFrame();

}
