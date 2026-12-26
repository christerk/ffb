package com.fumbbl.ffb.server.injury;

import com.fumbbl.ffb.ApothecaryStatus;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.mechanics.InjuryMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.TurnData;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.mechanic.RollMechanic;
import com.fumbbl.ffb.util.StringTool;

/**
 * Evaluates serious injuries, stun to KO, apothecary status, send to box data and sound of an injury context. Rolls no
 * dice, so it can be repeated on an already evaluated context.
 */
public class InjuryContextEvaluationService {

	public void evaluate(InjuryType injuryType, boolean stunIsTreatedAsKo, Player<?> defender,
		InjuryContext injuryContext, GameState gameState) {
		Game game = gameState.getGame();

		if (injuryContext.isSeriousInjury()) {
			RollMechanic rollMechanic =
				((RollMechanic) game.getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.ROLL.name()));
			injuryContext.setSeriousInjury(rollMechanic.interpretSeriousInjuryRoll(game, injuryContext));
			if (defender.hasSkillProperty(NamedProperties.requiresSecondCasualtyRoll)) {
				injuryContext.setSeriousInjuryDecay(rollMechanic.interpretSeriousInjuryRoll(game, injuryContext, true));
			}
		}

		if ((defender.hasSkillProperty(NamedProperties.convertStunToKO) || stunIsTreatedAsKo) &&
			(injuryContext.getInjury() != null) && (injuryContext.getInjury().getBase() == PlayerState.STUNNED)) {
			injuryContext.setInjury(new PlayerState(PlayerState.KNOCKED_OUT));
		}

		if (injuryContext.getPlayerState() != null) {
			if (injuryContext.isCasualty() || injuryContext.isKnockedOut()) {
				InjuryMechanic mechanic =
					(InjuryMechanic) game.getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.INJURY.name());
				injuryContext.setSufferedInjury(injuryContext.getPlayerState());
				if (!injuryType.canUseApo() ||
					(injuryContext.isKnockedOut() && defender.hasSkillProperty(NamedProperties.placedProneCausesInjuryRoll))) {
					injuryContext.setApothecaryStatus(ApothecaryStatus.NO_APOTHECARY);
				} else if (mechanic.canUseApo(game, defender, injuryContext.getPlayerState())) {
					injuryContext.setApothecaryStatus(ApothecaryStatus.DO_REQUEST);
				} else {
					injuryContext.setApothecaryStatus(ApothecaryStatus.NO_APOTHECARY);
				}
			}
		}

		if (injuryContext.isCasualty() || injuryContext.isKnockedOut() || injuryContext.isReserve()) {

			TurnData turnData;

			if (game.getTurnMode().isBombTurn() && gameState.getPassState() != null &&
				StringTool.isProvided(gameState.getPassState().getOriginalBombardier())) {
				if (game.getTeamHome().hasPlayer(game.getPlayerById(gameState.getPassState().getOriginalBombardier()))) {
					turnData = game.getTurnDataHome();
				} else {
					turnData = game.getTurnDataAway();
				}
			} else {
				turnData = game.getTurnData();
			}

			injuryContext.setSendToBoxTurn(turnData.getTurnNr());
			injuryContext.setSendToBoxHalf(game.getHalf());

			injuryContext.setSendToBoxReason(injuryType.sendToBoxReason());
		}

		if (injuryContext.getPlayerState() != null) {
			switch (injuryContext.getPlayerState().getBase()) {
				case PlayerState.RIP:
					injuryContext.setSound(SoundId.RIP);
					break;
				case PlayerState.SERIOUS_INJURY:
				case PlayerState.BADLY_HURT:
					injuryContext.setSound(SoundId.INJURY);
					break;
				case PlayerState.KNOCKED_OUT:
					injuryContext.setSound(SoundId.KO);
					break;
				default:
					if (injuryContext.getInjuryType().shouldPlayFallSound()) {
						injuryContext.setSound(SoundId.FALL);
					}
					break;
			}
		}
	}
}
