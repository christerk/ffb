package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2025)
public class ChainsawForSpp extends InjuryType {

	public ChainsawForSpp() {
		super("chainsawForSpp", true, SendToBoxReason.CHAINSAW);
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
