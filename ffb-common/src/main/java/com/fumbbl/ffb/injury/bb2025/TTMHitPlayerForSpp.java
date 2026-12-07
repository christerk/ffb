package com.fumbbl.ffb.injury.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2025)
public class TTMHitPlayerForSpp extends InjuryType {

	public TTMHitPlayerForSpp() {
		super("ttmHitPlayerForSpp", true, SendToBoxReason.HIT_BY_THROWN_PLAYER);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
