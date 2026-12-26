package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class TTMHitPlayer extends InjuryType {

	public TTMHitPlayer() {
		super("ttmHitPlayer", false, SendToBoxReason.HIT_BY_THROWN_PLAYER);
	}

}
