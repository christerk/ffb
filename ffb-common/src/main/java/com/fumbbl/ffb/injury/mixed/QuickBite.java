package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class QuickBite extends InjuryType {

	public QuickBite() {
		super("quickBite", false, SendToBoxReason.QUICK_BITE);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
