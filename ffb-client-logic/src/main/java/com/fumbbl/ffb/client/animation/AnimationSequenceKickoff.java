package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.layer.FieldLayerRangeRuler;
import com.fumbbl.ffb.client.sound.SoundEngine;

import javax.swing.Timer;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * @author Kalimar
 */
public class AnimationSequenceKickoff implements IAnimationSequence, ActionListener {

	private final AnimationFrame[] fFrames;

	private static final int _TIMER_DELAY = 100;
	private static final double[] PORTRAIT_SCALE_STEPS = {0.3, 0.35, 0.4, 0.45, 0.5, 0.55, 0.6, 0.65};
	private static final double[] LANDSCAPE_SCALE_STEPS = {0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0};
	private final Timer fTimer;
	private int fPosition;
	private FieldLayerRangeRuler fFieldLayer;

	protected AnimationSequenceKickoff(AnimationFrame[] pFrames) {
		fFrames = pFrames;
		fTimer = new Timer(_TIMER_DELAY, this);
	}

	private int fDelay;
	private IAnimationListener fListener;

	public static AnimationSequenceKickoff createAnimationSequence(String pIconProperty) {
		return new AnimationSequenceKickoff(new AnimationFrame[]{new AnimationFrame(pIconProperty, 0.5f, 100),
			new AnimationFrame(pIconProperty, 0.6f, 100), new AnimationFrame(pIconProperty, 0.7f, 100),
			new AnimationFrame(pIconProperty, 0.8f, 100), new AnimationFrame(pIconProperty, 0.9f, 100),
			new AnimationFrame(pIconProperty, 1.0f, 100), new AnimationFrame(pIconProperty, 1.0f, 100),
			new AnimationFrame(pIconProperty, 1.0f, 2000), new AnimationFrame(pIconProperty, 0.8f, 100),
			new AnimationFrame(pIconProperty, 0.6f, 100), new AnimationFrame(pIconProperty, 0.4f, 100),
			new AnimationFrame(pIconProperty, 0.2f, 100)});
	}

	public void play(FieldLayerRangeRuler pFieldLayer, IAnimationListener pListener) {
		fFieldLayer = pFieldLayer;
		fListener = pListener;
		fPosition = -1;
		fDelay = 0;
		fTimer.start();
	}

	public void actionPerformed(ActionEvent pE) {
		fDelay -= _TIMER_DELAY;
		if (fDelay > 0) {
			return;
		}
		if (fPosition >= 0) {
			fFrames[fPosition].clear();
		}
		if (fPosition < fFrames.length - 1) {
			fPosition++;
			fDelay = fFrames[fPosition].getTime();
			drawCurrentFrame();
			fFieldLayer.setActiveAnimation(this);
			if (fFrames[fPosition].getSound() != null) {
				SoundEngine soundEngine = fFieldLayer.getClient().getUserInterface().getSoundEngine();
				String soundSetting = fFieldLayer.getClient().getProperty(CommonProperty.SETTING_SOUND_MODE);
				if (IClientPropertyValue.SETTING_SOUND_ON.equals(soundSetting)
					|| (IClientPropertyValue.SETTING_SOUND_MUTE_SPECTATORS.equals(soundSetting))) {
					soundEngine.playSound(fFrames[fPosition].getSound());
				}
			}
		} else {
			fTimer.stop();
			fPosition = -1;
			fFieldLayer.clearActiveAnimation(this);
		}
		fFieldLayer.getClient().getUserInterface().getFieldComponent().refresh();
		if ((fPosition < 0) && (fListener != null)) {
			fListener.animationFinished();
		}
	}

	@Override
	public void drawCurrentFrame() {
		if (fPosition >= 0) {
			PitchViewport pitchViewport = fFieldLayer.getClient().getUserInterface().getPitchViewport();
			Dimension fieldSize = pitchViewport.fieldSize();
			double[] scaleSteps = pitchViewport.getLayout().isPortrait() ? PORTRAIT_SCALE_STEPS : LANDSCAPE_SCALE_STEPS;
			double scale = scaleSteps[Math.min(fPosition, scaleSteps.length - 1)];
			fFrames[fPosition].drawCenteredAndScaled(fFieldLayer, fieldSize.width / 2, fieldSize.height / 2, scale);
		}
	}

}
