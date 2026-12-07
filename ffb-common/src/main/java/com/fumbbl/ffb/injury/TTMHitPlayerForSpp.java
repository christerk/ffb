package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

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
