package com.fumbbl.ffb.server.injury.injuryType.mixed;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.injury.mixed.PilingOnKnockedOut;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.server.step.IStep;

@RulesCollection(Rules.BB2016)
@RulesCollection(Rules.BB2020)
public class InjuryTypePilingOnKnockedOut extends InjuryTypeServer<PilingOnKnockedOut> {
	public InjuryTypePilingOnKnockedOut(IStep step) {
		super(new PilingOnKnockedOut());
	}

	@Override
	public void handleInjury(IStep step, Game game, GameState gameState, DiceRoller diceRoller,
	                         Player<?> pAttacker, Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate, InjuryContext pOldInjuryContext,
	                         ApothecaryMode pApothecaryMode) {

		injuryContext.setArmorBroken(true);

		injuryContext.setInjury(new PlayerState(PlayerState.KNOCKED_OUT));

	}
}