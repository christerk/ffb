package com.fumbbl.ffb.injury.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2025)
public class BlockProneForSpp extends InjuryType {

	public BlockProneForSpp() {
		super("blockProneForSpp", true, SendToBoxReason.BLOCKED);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

	@Override
	public boolean isBlock() {
		return true;
	}
}
