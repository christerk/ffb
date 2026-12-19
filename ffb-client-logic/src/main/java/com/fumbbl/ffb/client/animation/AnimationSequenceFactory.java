package com.fumbbl.ffb.client.animation;

import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.model.Animation;

/**
 * @author Kalimar
 */
public class AnimationSequenceFactory {

	private static final AnimationSequenceFactory _INSTANCE = new AnimationSequenceFactory();

	public static AnimationSequenceFactory getInstance() {
		return _INSTANCE;
	}

	private AnimationSequenceFactory() {
		super();
	}

	public IAnimationSequence getAnimationSequence(FantasyFootballClient pClient, Animation pAnimation) {
		if ((pAnimation == null) || (pAnimation.getAnimationType() == null)) {
			return null;
		}
		PitchViewport pitchViewport = pClient.getUserInterface().getPitchViewport();
		PitchDimensionProvider dimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();

		switch (pAnimation.getAnimationType()) {
			case KICKOFF_BLITZ:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_BLITZ);
			case KICKOFF_BLIZZARD:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_BLIZZARD);
			case KICKOFF_BRILLIANT_COACHING:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_BRILLIANT_COACHING);
			case KICKOFF_CHEERING_FANS:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_CHEERING_FANS);
			case KICKOFF_GET_THE_REF:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_GET_THE_REF);
			case KICKOFF_HIGH_KICK:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_HIGH_KICK);
			case KICKOFF_NICE:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_NICE);
			case KICKOFF_PERFECT_DEFENSE:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_PERFECT_DEFENSE);
			case KICKOFF_SOLID_DEFENSE:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_SOLID_DEFENCE);
			case KICKOFF_PITCH_INVASION:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_PITCH_INVASION);
			case KICKOFF_POURING_RAIN:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_POURING_RAIN);
			case KICKOFF_QUICK_SNAP:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_QUICK_SNAP);
			case KICKOFF_RIOT:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_RIOT);
			case KICKOFF_TIMEOUT:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_TIMEOUT);
			case KICKOFF_SWELTERING_HEAT:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_SWELTERING_HEAT);
			case KICKOFF_THROW_A_ROCK:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_THROW_A_ROCK);
			case KICKOFF_OFFICIOUS_REF:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_OFFICIOUS_REF);
			case KICKOFF_VERY_SUNNY:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_VERY_SUNNY);
			case KICKOFF_CHARGE:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_CHARGE);
			case KICKOFF_DODGY_SNACK:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_KICKOFF_DODGY_SNACK);
			case SPELL_FIREBALL:
				return AnimationSequenceSpecialEffect.createAnimationSequenceFireball(pAnimation.getStartCoordinate());
			case SPELL_LIGHTNING:
				return AnimationSequenceSpecialEffect.createAnimationSequenceLightning(pAnimation.getStartCoordinate());
			case SPELL_ZAP:
				return AnimationSequenceSpecialEffect.createAnimationSequenceZap(pAnimation.getStartCoordinate());
			case BOMB_EXPLOSION:
				return AnimationSequenceSpecialEffect.createAnimationSequenceBomb(pAnimation.getStartCoordinate());
			case PASS:
				return AnimationSequenceThrowing.createAnimationSequencePass(pClient, pAnimation);
			case KICK:
				return AnimationSequenceThrowing.createAnimationSequenceKick(pClient, pAnimation);
			case HAIL_MARY_PASS:
				return AnimationSequenceThrowing.createAnimationSequenceHailMaryPass(pClient, pAnimation);
			case THROW_TEAM_MATE:
				return AnimationSequenceThrowing.createAnimationSequenceThrowTeamMate(pClient, pAnimation);
			case THROW_A_ROCK:
				return AnimationSequenceThrowing.createAnimationSequenceThrowARock(pClient, pAnimation);
			case THROW_BOMB:
				return AnimationSequenceThrowing.createAnimationSequenceThrowBomb(pClient, pAnimation);
			case HAIL_MARY_BOMB:
				return AnimationSequenceThrowing.createAnimationSequenceHailMaryBomb(pClient, pAnimation);
			case CARD:
				return AnimationSequenceCard.createAnimationSequence(pClient, pAnimation);
			case THROW_KEG:
				return AnimationSequenceThrowing.createAnimationSequenceThrowKeg(pClient, pAnimation);
			case FUMBLED_KEG:
				return AnimationSequenceSpecialEffect.createAnimationFumbledKeg(pAnimation.getStartCoordinate());
			case TRICKSTER:
				return AnimationSequenceChained.createAnimationSequenceTrickster(pClient, pAnimation);
			case THEN_I_STARTED_BLASTIN:
				return AnimationSequenceChained.createAnimationSequenceBlastin(pAnimation);
			case PRAYER_TREACHEROUS_TRAPDOOR:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_TRAPDOOR);
			case PRAYER_BAD_HABITS:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_BAD_HABITS);
			case PRAYER_FOULING_FRENZY:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_FOULING_FRENZY);
			case PRAYER_FRIENDS_WITH_THE_REF:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_FRIENDS_WITH_THE_REF);
			case PRAYER_UNDER_SCRUTINY:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_UNDER_SCRUTINY);
			case PRAYER_FAN_INTERACTION:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_FAN_INTERACTION);
			case PRAYER_GREASY_CLEATS:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_GREASY_CLEATS);
			case PRAYER_IRON_MAN:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_IRON_MAN);
			case PRAYER_INTENSIVE_TRAINING:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_INTENSIVE_TRAINING);
			case PRAYER_KNUCKLE_DUSTERS:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_KNUCKLE_DUSTERS);
			case PRAYER_STILETTO:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_STILETTO);
			case PRAYER_THROW_A_ROCK:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_THROW_A_ROCK);
			case PRAYER_NECESSARY_VIOLENCE:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_NECESSARY_VIOLENCE);
			case PRAYER_PERFECT_PASSING:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_PERFECT_PASSING);
			case PRAYER_MOLES_UNDER_THE_PITCH:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_MOLES_UNDER_THE_PITCH);
			case PRAYER_BLESSED_STATUE_OF_NUFFLE:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_BLESSED_STATUE_OF_NUFFLE);
			case BREATHE_FIRE:
				return AnimationSequenceMovingEffect.createAnimationSequenceBreatheFire(pAnimation.getStartCoordinate(), pAnimation.getEndCoordinate(), dimensionProvider, pitchViewport);
			case PRAYER_DAZZLING_CATCHING:
				return AnimationSequenceKickoff.createAnimationSequence(IIconProperty.ANIMATION_PRAYER_DAZZLING_CATCHING);
			default:
				return null;
		}
	}

}
