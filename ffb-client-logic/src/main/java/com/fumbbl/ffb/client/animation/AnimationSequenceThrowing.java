package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.PlayerIconFactory;
import com.fumbbl.ffb.client.layer.FieldLayerRangeRuler;
import com.fumbbl.ffb.client.sound.SoundEngine;
import com.fumbbl.ffb.model.Animation;
import com.fumbbl.ffb.model.AnimationType;
import com.fumbbl.ffb.model.Player;

import javax.swing.Timer;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.function.Function;

/**
 * @author Kalimar
 */
public class AnimationSequenceThrowing implements IAnimationSequence, ActionListener {

	protected AnimationSequenceThrowing(AnimationType pAnimationType, Function<DimensionProvider, BufferedImage> animatedIcon,
																			FieldCoordinate pStartCoordinate, FieldCoordinate pEndCoordinate, FieldCoordinate pInterceptorCoordinate,
																			SoundId pSound, PitchDimensionProvider dimensionProvider, PitchViewport pitchViewport) {
		fAnimationType = pAnimationType;
		this.animatedIcon = animatedIcon;
		fSound = pSound;
		fTimer = new Timer((int) (20 / dimensionProvider.effectiveScale()), this);
		this.animationProjector = new AnimationProjector(pStartCoordinate, pEndCoordinate, pInterceptorCoordinate, pitchViewport,
			new CoordinateBasedSteppingStrategy(pStartCoordinate, pEndCoordinate));
	}

	public static AnimationSequenceThrowing createAnimationSequencePass(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.PASS,
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.GAME_BALL, provider),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowBomb(FantasyFootballClient pClient,
			Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.THROW_BOMB,
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.GAME_BOMB, provider),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowARock(FantasyFootballClient pClient,
			Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.THROW_A_ROCK,
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.GAME_ROCK, provider),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceKick(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.KICK,
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.GAME_BALL_BIG, provider),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.KICK, dimensionProvider, pitchViewport);
	}

	private final AnimationType fAnimationType;

	public static AnimationSequenceThrowing createAnimationSequenceHailMaryPass(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.HAIL_MARY_PASS,
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.GAME_BALL_BIG, provider),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	private final Function<DimensionProvider, BufferedImage> animatedIcon;
	private final SoundId fSound;
	private final Timer fTimer;

	private final AnimationProjector animationProjector;

	private Rectangle fLastIconBounds;

	private FieldLayerRangeRuler fFieldLayer;
	private IAnimationListener fListener;

	public static AnimationSequenceThrowing createAnimationSequenceHailMaryBomb(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(AnimationType.HAIL_MARY_BOMB,
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.GAME_BOMB_BIG, provider),
			pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), pAnimation.getInterceptorCoordinate(),
			SoundId.THROW, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowTeamMate(FantasyFootballClient pClient, Animation pAnimation) {
		Player<?> thrownPlayer = pClient.getGame().getPlayerById(pAnimation.getThrownPlayerId());
		boolean homePlayer = pClient.getGame().getTeamHome().hasPlayer(thrownPlayer);
		PlayerIconFactory playerIconFactory = pClient.getUserInterface().getPlayerIconFactory();
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		Function<DimensionProvider, BufferedImage> playerIcon = provider -> playerIconFactory.getBasicIcon(
			pClient, thrownPlayer, homePlayer, false, pAnimation.isWithBall(), false, provider);
		return new AnimationSequenceThrowing(AnimationType.THROW_TEAM_MATE, playerIcon, pAnimation.getStartCoordinate(),
			pAnimation.getEndCoordinate(), null, SoundId.WOOOAAAH, dimensionProvider, pitchViewport);
	}

	public static AnimationSequenceThrowing createAnimationSequenceThrowKeg(FantasyFootballClient pClient, Animation pAnimation) {
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		return new AnimationSequenceThrowing(pAnimation.getAnimationType(),
			provider -> pClient.getUserInterface().getIconCache().getIconByProperty(IIconProperty.ACTION_BEER_BARREL_BASH, provider),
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

	@Override
	public void drawCurrentFrame() {
		DimensionProvider dimensionProvider = fFieldLayer.getClient().getUserInterface().getPitchDimensionProvider();
		BufferedImage icon = animatedIcon.apply(dimensionProvider);
		Dimension position = animationProjector.getCurrentDimension();
		double scale = animationProjector.findScale(fAnimationType);
		fLastIconBounds = fFieldLayer.drawCenteredAndScaled(icon, position.width, position.height, 1.0f, scale, scale);
	}
}
