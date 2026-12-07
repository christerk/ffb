package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class EatPlayer extends InjuryType {

	public EatPlayer() {
		super("eatPlayer", false, SendToBoxReason.EATEN);
	}

	@Override
	public boolean canUseApo() {
		return false;
	}

}
