package com.fumbbl.ffb.server.injury.injuryType.common;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.common.KTMCrowd;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.server.step.IStep;

@RulesCollection(Rules.COMMON)
public class InjuryTypeKTMCrowd extends InjuryTypeServer<KTMCrowd> {
	public InjuryTypeKTMCrowd() {
		super(new KTMCrowd());
	}

	@Override
	public void handleInjury(IStep step, Game game, GameState gameState, DiceRoller diceRoller,
	                         Player<?> pAttacker, Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate, InjuryContext pOldInjuryContext,
	                         ApothecaryMode pApothecaryMode) {

		if (!injuryContext.isArmorBroken()) {
			injuryContext.setArmorBroken(true);
		}

		if (injuryContext.isArmorBroken()) {
			injuryContext.setInjury(new PlayerState(PlayerState.KNOCKED_OUT));
		} else {
			injuryContext.setInjury(new PlayerState(PlayerState.PRONE));
		}

	}
}