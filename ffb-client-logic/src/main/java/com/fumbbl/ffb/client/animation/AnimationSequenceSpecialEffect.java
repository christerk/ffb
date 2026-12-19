package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.client.layer.FieldLayerRangeRuler;
import com.fumbbl.ffb.client.sound.SoundEngine;

import javax.swing.Timer;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 
 * @author Kalimar
 */
public class AnimationSequenceSpecialEffect implements IAnimationSequence, ActionListener {

	public static AnimationSequenceSpecialEffect createAnimationSequenceBomb(FieldCoordinate pCoordinate) {
		return new AnimationSequenceSpecialEffect(pCoordinate,
			new AnimationFrame[]{
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_1, 1.0f, 100, SoundId.EXPLODE),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_2, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_3, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_4, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_5, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_6, 1.0f, 200),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_6, 0.7f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_6, 0.5f, 100),
						new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_6, 0.2f, 100) });
	}

	public static AnimationSequenceSpecialEffect createAnimationSequenceFireball(FieldCoordinate pCoordinate) {
		return new AnimationSequenceSpecialEffect(pCoordinate, new AnimationFrame[]{
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_1, 1.0f, 100, SoundId.FIREBALL),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_2, 1.0f, 100),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_3, 1.0f, 100),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_4, 1.0f, 100),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_5, 1.0f, 100),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_6, 1.0f, 100),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_7, 1.0f, 100),
			new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_8, 1.0f, IIconProperty.ANIMATION_FIREBALL_SMOKE_1,
				1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_8, 0.7f, IIconProperty.ANIMATION_FIREBALL_SMOKE_2,
						1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_EXPLOSION_8, 0.5f, IIconProperty.ANIMATION_FIREBALL_SMOKE_3,
						1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_SMOKE_3, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_SMOKE_4, 0.7f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_FIREBALL_SMOKE_4, 0.5f, 100) });
	}

	public static AnimationSequenceSpecialEffect createAnimationSequenceLightning(FieldCoordinate pCoordinate) {
		return new AnimationSequenceSpecialEffect(pCoordinate,
			new AnimationFrame[]{new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_01, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_02, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_03, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_04, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_05, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_06, 1.0f, 200),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_07, 1.0f, 200, SoundId.LIGHTNING),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_06, 1.0f, 200),
				new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_07, 1.0f, 200, SoundId.LIGHTNING),
						new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_06, 1.0f, 200),
						new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_08, 1.0f, 100),
						new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_09, 1.0f, 100),
						new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_10, 1.0f, 100),
						new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_11, 1.0f, 100),
						new AnimationFrame(IIconProperty.ANIMATION_LIGHTNING_12, 1.0f, 100) });
	}

	public static AnimationSequenceSpecialEffect createAnimationSequenceZap(FieldCoordinate pCoordinate) {
		return new AnimationSequenceSpecialEffect(pCoordinate,
			new AnimationFrame[]{new AnimationFrame(IIconProperty.ANIMATION_ZAP_01, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_02, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_03, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_04, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_05, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_06, 1.0f, 200),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_07, 1.0f, 200, SoundId.ZAP),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_06, 1.0f, 200),
				new AnimationFrame(IIconProperty.ANIMATION_ZAP_07, 1.0f, 200, SoundId.ZAP),
					new AnimationFrame(IIconProperty.ANIMATION_ZAP_06, 1.0f, 200),
					new AnimationFrame(IIconProperty.ANIMATION_ZAP_08, 1.0f, 100),
					new AnimationFrame(IIconProperty.ANIMATION_ZAP_09, 1.0f, 100),
					new AnimationFrame(IIconProperty.ANIMATION_ZAP_10, 1.0f, 100),
					new AnimationFrame(IIconProperty.ANIMATION_ZAP_11, 1.0f, 100),
					new AnimationFrame(IIconProperty.ANIMATION_ZAP_12, 1.0f, 100)});
	}

	private final AnimationFrame[] fFrames;

	private static final int _TIMER_DELAY = 100;
	private final Timer fTimer;
	private int fPosition;
	private final FieldCoordinate fCoordinate;
	private FieldLayerRangeRuler fFieldLayer;

	public static AnimationSequenceSpecialEffect createAnimationFumbledKeg(FieldCoordinate pCoordinate) {
		return new AnimationSequenceSpecialEffect(pCoordinate,
			new AnimationFrame[]{
				new AnimationFrame(IIconProperty.ANIMATION_KEG_FUMBLE_00, 1.0f, 100, SoundId.THROW),
				new AnimationFrame(IIconProperty.ANIMATION_KEG_FUMBLE_30, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_KEG_FUMBLE_60, 1.0f, 150),
				new AnimationFrame(IIconProperty.ANIMATION_KEG_FUMBLE_90, 1.0f, 150),
				new AnimationFrame(IIconProperty.ANIMATION_KEG_FUMBLE_120, 1.0f, 100),
				new AnimationFrame(IIconProperty.ANIMATION_KEG_FUMBLE_150, 1.0f, 100)});
	}

	private int fDelay;
	private IAnimationListener fListener;

	protected AnimationSequenceSpecialEffect(FieldCoordinate pCoordinate, AnimationFrame[] pFrames) {
		fCoordinate = pCoordinate;
		fFrames = pFrames;
		fTimer = new Timer(_TIMER_DELAY, this);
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
			fFrames[fPosition].draw(fFieldLayer, fCoordinate);
		}
	}

}
