package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.PlayerAppearance;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.layer.FieldLayerRangeRuler;
import com.fumbbl.ffb.client.sound.SoundEngine;
import com.fumbbl.ffb.model.Animation;
import com.fumbbl.ffb.model.AnimationType;
import com.fumbbl.ffb.model.Player;

import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;

import javax.swing.Timer;

/**
 * @author Kalimar
 */
public class AnimationSequenceThrowing implements IAnimationSequence, ActionListener {

	protected AnimationSequenceThrowing(AnimationType pAnimationType, FrameRenderer frameRenderer,
																			FieldCoordinate pStartCoordinate, FieldCoordinate pEndCoordinate, FieldCoordinate pInterceptorCoordinate,
																			SoundId pSound, PitchDimensionProvider dimensionProvider, PitchViewport pitchViewport) {
		fAnimationType = pAnimationType;
		this.frameRenderer = frameRenderer;
		fSound = pSound;
		fTimer = new Timer((int) (20 / dimensionProvider.effectiveScale()), this);
		this.animationProjector = new AnimationProjector(pStartCoordinate, pEndCoordinate, pInterceptorCoordinate, pitchViewport,
			new CoordinateBasedSteppingStrategy(pStartCoordinate, pEndCoordinate));
	}

	public static AnimationSequenceThrowing createAnimationSequencePass(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.PASS, iconRenderer(IIconProperty.GAME_BALL),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowBomb(FantasyFootballClient pClient,
			Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.THROW_BOMB, iconRenderer(IIconProperty.GAME_BOMB),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowARock(FantasyFootballClient pClient,
			Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.THROW_A_ROCK, iconRenderer(IIconProperty.GAME_ROCK),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceKick(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.KICK, iconRenderer(IIconProperty.GAME_BALL_BIG),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.KICK, dimensionProvider, pitchViewport);
	}

	private final AnimationType fAnimationType;

	public static AnimationSequenceThrowing createAnimationSequenceHailMaryPass(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.HAIL_MARY_PASS, iconRenderer(IIconProperty.GAME_BALL_BIG),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	private final FrameRenderer frameRenderer;
	private final SoundId fSound;
	private final Timer fTimer;

	private final AnimationProjector animationProjector;

	private Rectangle fLastIconBounds;

	private FieldLayerRangeRuler fFieldLayer;
	private IAnimationListener fListener;

	public static AnimationSequenceThrowing createAnimationSequenceHailMaryBomb(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.HAIL_MARY_BOMB, iconRenderer(IIconProperty.GAME_BOMB_BIG),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowTeamMate(FantasyFootballClient pClient,
			Animation pAnimation) {
		Player<?> thrownPlayer = pClient.getGame().getPlayerById(pAnimation.getThrownPlayerId());
		boolean homePlayer = pClient.getGame().getTeamHome().hasPlayer(thrownPlayer);
		PlayerAppearance appearance = PlayerAppearance.basic(pClient, thrownPlayer, homePlayer, false,
				pAnimation.isWithBall(), false);

		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();

		FrameRenderer playerRenderer = (layer, projector, scale) -> layer.drawPlayer(appearance,
				projector.getCurrentWorldPosition(), scale);

		return new AnimationSequenceThrowing(AnimationType.THROW_TEAM_MATE, playerRenderer, pAnimation.getStartCoordinate(),
				pAnimation.getEndCoordinate(), null, SoundId.WOOOAAAH, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowKeg(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(pAnimation.getAnimationType(), iconRenderer(IIconProperty.ACTION_BEER_BARREL_BASH),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public void play(FieldLayerRangeRuler pFieldLayer, IAnimationListener pListener) {

		fFieldLayer = pFieldLayer;
		fListener = pListener;
		fLastIconBounds = null;

		String soundSetting = fFieldLayer.getClient().getProperty(CommonProperty.SETTING_SOUND_MODE);
		if ((fSound != null) && (IClientPropertyValue.SETTING_SOUND_ON.equals(soundSetting)
				|| IClientPropertyValue.SETTING_SOUND_MUTE_SPECTATORS.equals(soundSetting))) {
			SoundEngine soundEngine = fFieldLayer.getClient().getUserInterface().getSoundEngine();
			soundEngine.playSound(fSound);
		}

		fTimer.start();

	}

	public void actionPerformed(ActionEvent pE) {

		fFieldLayer.clear(fLastIconBounds, true);

		boolean stopAnimation = animationProjector.updateCurrentDimension();
		drawCurrentFrame();
		fFieldLayer.setActiveAnimation(this);
		fFieldLayer.getClient().getUserInterface().getFieldComponent().refresh();

		if (stopAnimation) {
			fTimer.stop();
			fFieldLayer.clear(fLastIconBounds, true);
			fFieldLayer.clearActiveAnimation(this);
			fListener.animationFinished();
		}
	}

	private static FrameRenderer iconRenderer(String iconProperty) {
		return (layer, projector, scale) -> {
			UserInterface userInterface = layer.getClient().getUserInterface();
			BufferedImage icon = userInterface.getIconCache().getIconByProperty(
					iconProperty, userInterface.getPitchDimensionProvider());
			Dimension position = projector.getCurrentDimension();
			return layer.drawCenteredAndScaled(icon, position.width, position.height, 1.0f, scale, scale);
		};
	}

	@Override
	public void drawCurrentFrame() {
		double scale = animationProjector.findScale(fAnimationType);
		fLastIconBounds = frameRenderer.draw(fFieldLayer, animationProjector, scale);
	}

	@FunctionalInterface
	private interface FrameRenderer {
		Rectangle draw(FieldLayerRangeRuler layer, AnimationProjector projector, double scale);
	}
}
