package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2025)
public class DropDodgeForSpp extends InjuryType {

	public DropDodgeForSpp() {
		super("dropDodgeForSpp", true, SendToBoxReason.DODGE_FAIL);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
