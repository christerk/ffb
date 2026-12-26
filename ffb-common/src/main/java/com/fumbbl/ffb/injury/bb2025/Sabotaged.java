package com.fumbbl.ffb.injury.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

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
