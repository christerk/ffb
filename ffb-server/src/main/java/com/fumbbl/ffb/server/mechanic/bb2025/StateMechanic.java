package com.fumbbl.ffb.server.mechanic.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.LeaderState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.factory.ReportFactory;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.injury.context.InjuryModification;
import com.fumbbl.ffb.injury.context.ModifiedInjuryContext;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.InducementSet;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.TurnData;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.SkillUsageType;
import com.fumbbl.ffb.report.ReportId;
import com.fumbbl.ffb.report.ReportInjury;
import com.fumbbl.ffb.report.ReportLeader;
import com.fumbbl.ffb.report.ReportStartHalf;
import com.fumbbl.ffb.report.logcontrol.SkipInjuryParts;
import com.fumbbl.ffb.report.mixed.ReportPumpUpTheCrowdReRoll;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.util.UtilCards;

@RulesCollection(RulesCollection.Rules.BB2025)
public class StateMechanic extends com.fumbbl.ffb.server.mechanic.StateMechanic {
	@Override
	public void updateLeaderReRollsForTeam(TurnData turnData, Team team, FieldModel fieldModel, IStep step) {
		if (!LeaderState.USED.equals(turnData.getLeaderState())) {
			if (step.getGameState().hasLeader(team)) {
				if (LeaderState.NONE.equals(turnData.getLeaderState())) {
					turnData.setLeaderState(LeaderState.AVAILABLE);
					turnData.setReRolls(turnData.getReRolls() + 1);
					step.getResult().addReport(new ReportLeader(team.getId(), turnData.getLeaderState()));
				}
			} else {
				if (LeaderState.AVAILABLE.equals(turnData.getLeaderState())) {
					turnData.setLeaderState(LeaderState.NONE);
					turnData.setReRolls(Math.max(turnData.getReRolls() - 1, 0));
					step.getResult().addReport(new ReportLeader(team.getId(), turnData.getLeaderState()));
				}
			}
		}
	}

	public void startHalf(IStep pStep, int pHalf) {
		GameState gameState = pStep.getGameState();
		Game game = gameState.getGame();
		game.setHalf(pHalf);
		game.getTurnDataHome().setTurnNr(0);
		game.getTurnDataAway().setTurnNr(0);
		if (game.isHomeFirstOffense()) {
			game.setHomePlaying(game.getHalf() % 2 == 0);
		} else {
			game.setHomePlaying(game.getHalf() % 2 > 0);
		}
		game.getFieldModel().setBallCoordinate(null);
		game.getFieldModel().setBallInPlay(false);
		pStep.getResult().addReport(new ReportStartHalf(game.getHalf()));
		// handle Apothecaries + Wandering Apothecaries
		if (game.getHalf() <= 1) {
			addApothecaries(pStep, true);
			addApothecaries(pStep, false);
		}
		// handle ReRolls + Extra Team Training
		if (game.getHalf() <= 2) {
			addReRolls(pStep, true);
			addReRolls(pStep, false);
		}

		resetLeaderState(gameState);
		resetSpecialSkillsAtHalfTime(game);
		resetInducements(game);
	}

	private void resetLeaderState(GameState gameState) {
		Game game = gameState.getGame();
		if (game.getHalf() <= 2) {
			gameState.resetLeaders();
			game.getTurnDataHome().setLeaderState(LeaderState.NONE);
			game.getTurnDataAway().setLeaderState(LeaderState.NONE);
		}
	}

	private void resetInducements(Game game) {
		if (game.getHalf() <= 2) {
			resetInducements(game.getTurnDataHome().getInducementSet());
			resetInducements(game.getTurnDataAway().getInducementSet());
		}
	}

	private void resetInducements(InducementSet inducementSet) {
		resetInducement(inducementSet, inducementSet.forUsage(Usage.CONDITIONAL_REROLL));
	}

	private void resetInducement(InducementSet inducementSet, InducementType inducementType) {
		Inducement inducement = inducementSet.get(inducementType);
		if (inducement != null) {
			inducement.setUses(0);
			inducementSet.addInducement(inducement);
		}
	}

	private void resetSpecialSkillsAtHalfTime(Game game) {
		if (game.getHalf() <= 2) {
			for (Player<?> player : game.getPlayers()) {
				player.resetUsedSkills(SkillUsageType.ONCE_PER_HALF, game);
			}
		}
		resetSpecialSkillAtEndOfDrive(game);
	}

	public void reportInjury(IStep step, InjuryResult injuryResult) {
		InjuryContext injuryContext = injuryResult.injuryContext();
		if (injuryResult.getTree() != null || (!(injuryContext instanceof ModifiedInjuryContext)
			&& injuryContext.getModifiedInjuryContext() == null)) {
			reportInjuryParts(step, injuryResult);
			return;
		}

		SkipInjuryParts skip = injuryResult.isPreRegeneration() ? SkipInjuryParts.CAS : SkipInjuryParts.EVERYTHING_BUT_CAS;
		boolean playSound = true;
		if (injuryContext instanceof ModifiedInjuryContext) {
			InjuryModification modification = ((ModifiedInjuryContext) injuryContext).getModification();
			if (modification == InjuryModification.INJURY) {
				skip = injuryResult.isPreRegeneration() ? SkipInjuryParts.ARMOUR_AND_CAS : SkipInjuryParts.EVERYTHING_BUT_CAS;
			}
		} else if (injuryContext.getModifiedInjuryContext() != null && injuryResult.isPreRegeneration()) {
			// a declined modification only needs special handling while armour and injury are reported,
			// after regeneration only the cas part is reported like for any other injury
			InjuryModification modification = injuryContext.getModifiedInjuryContext().getModification();
			if (injuryResult.isAlreadyReported()) {
				switch (modification) {
					case ARMOUR:
						skip = injuryResult.isPreRegeneration() ? SkipInjuryParts.ARMOUR_AND_CAS : SkipInjuryParts.ARMOUR;
						break;
					case INJURY:
						skip = SkipInjuryParts.ARMOUR_AND_INJURY;
						break;
					default:
						break;
				}
				injuryResult.setAlreadyReported(false);
			} else {
				playSound = false;
				switch (modification) {
					case ARMOUR:
						skip = SkipInjuryParts.INJURY;
						break;
					case INJURY:
						skip = SkipInjuryParts.CAS;
						break;
					default:
						break;
				}
			}
		}

		if (injuryResult.isAlreadyReported()) {
			return;
		}

		ReportFactory factory = step.getGameState().getGame().getFactory(FactoryType.Factory.REPORT);
		ReportInjury reportInjury = (ReportInjury) factory.forId(ReportId.INJURY);
		step.getResult().addReport(reportInjury.init(injuryContext, skip));
		if (playSound) {
			step.getResult().setSound(injuryContext.getSound());
		}
		injuryResult.setAlreadyReported(true);
	}

	/**
	 * Parts of the injury already shown while modifications were decided are not reported again.
	 */
	private void reportInjuryParts(IStep step, InjuryResult injuryResult) {
		if (injuryResult.isAlreadyReported()) {
			return;
		}
		InjuryContext injuryContext = injuryResult.injuryContext();
		SkipInjuryParts skip = null;
		if (!injuryResult.isPreRegeneration()) {
			skip = SkipInjuryParts.EVERYTHING_BUT_CAS;
		} else if (!injuryResult.isArmourReported()) {
			skip = SkipInjuryParts.CAS;
		} else if (!injuryResult.isInjuryReported()) {
			skip = SkipInjuryParts.ARMOUR_AND_CAS;
		}
		if (skip != null) {
			ReportFactory factory = step.getGameState().getGame().getFactory(FactoryType.Factory.REPORT);
			ReportInjury reportInjury = (ReportInjury) factory.forId(ReportId.INJURY);
			step.getResult().addReport(reportInjury.init(injuryContext, skip));
		}
		step.getResult().setSound(injuryContext.getSound());
		if (injuryResult.isPreRegeneration()) {
			injuryResult.setArmourReported(true);
			injuryResult.setInjuryReported(true);
		}
		injuryResult.setAlreadyReported(true);
	}

	public boolean handlePumpUp(IStep pStep, InjuryResult pInjuryResult) {
		GameState gameState = pStep.getGameState();
		Game game = gameState.getGame();

		Player<?> attacker = game.getPlayerById(pInjuryResult.injuryContext().getAttackerId());

		InjuryType injuryType = pInjuryResult.injuryContext().getInjuryType();
		if (game.getActingTeam().hasPlayer(attacker) && !game.getFieldModel().getPlayerState(attacker).isProneOrStunned() &&
			pInjuryResult.injuryContext().isCasualty() && injuryType != null && injuryType.isBlock() &&
			UtilCards.hasUnusedSkillWithProperty(attacker, NamedProperties.grantsTeamReRollWhenCausingBlockCas)) {
			TurnData turnData = game.getTurnData();
			turnData.setReRolls(turnData.getReRolls() + 1);
			turnData.setReRollsPumpUpTheCrowdOneDrive(turnData.getReRollsPumpUpTheCrowdOneDrive() + 1);
			attacker.markUsed(attacker.getSkillWithProperty(NamedProperties.grantsTeamReRollWhenCausingBlockCas), game);
			pStep.getResult().addReport(new ReportPumpUpTheCrowdReRoll(attacker.getId()));
			pStep.getResult().setSound(SoundId.PUMP_CROWD);
			return true;
		}

		return false;
	}
}
