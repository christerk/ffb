package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class Chainsaw extends InjuryType {

	public Chainsaw() {
		super("chainsaw", false, SendToBoxReason.CHAINSAW);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

	@Override
	public boolean isChainsaw() {
		return true;
	}
}
