package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2025)
public class Sabotaged extends InjuryType {

	public Sabotaged() {
		super("sabotaged", false, SendToBoxReason.SABOTAGED);
	}

	@Override
	public boolean isCausedByOpponent() {
		return false;
	}
}
