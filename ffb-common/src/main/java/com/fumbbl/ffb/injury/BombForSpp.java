package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2025)
public class BombForSpp extends InjuryType {

	public BombForSpp() {
		super("bombForSpp", true, SendToBoxReason.BOMB);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
