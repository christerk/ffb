package com.fumbbl.ffb.injury.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2025)
public class Saboteur extends InjuryType {

	public Saboteur() {
		super("saboteur", false, SendToBoxReason.SABOTEUR);
	}

	@Override
	public boolean isCausedByOpponent() {
		return false;
	}

	@Override
	public boolean canUseApo() {
		return false;
	}

	@Override
	public boolean fallingDownCausesTurnover() {
		return false;
	}
}

