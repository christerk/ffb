package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class TTMHitPlayer extends InjuryType {

	public TTMHitPlayer() {
		super("ttmHitPlayer", false, SendToBoxReason.HIT_BY_THROWN_PLAYER);
	}

}
