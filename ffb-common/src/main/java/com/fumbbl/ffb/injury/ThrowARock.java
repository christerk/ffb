package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class ThrowARock extends InjuryType {

	public ThrowARock() {
		super("throwARock", false, SendToBoxReason.HIT_BY_ROCK);
	}

}
