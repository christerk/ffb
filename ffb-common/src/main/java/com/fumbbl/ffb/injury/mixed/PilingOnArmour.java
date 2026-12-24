package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2016)
@RulesCollection(Rules.BB2020)
public class PilingOnArmour extends InjuryType {

	public PilingOnArmour() {
		super("pilingOnArmor", true, SendToBoxReason.PILED_ON);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
