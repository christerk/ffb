package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class FoulForSpp extends InjuryType {

	public FoulForSpp() {
		this("foulForSpp");
	}

	public FoulForSpp(String name) {
		super(name, true, SendToBoxReason.FOULED);
	}

	@Override
	public boolean shouldPlayFallSound() {
		return false;
	}

	@Override
	public boolean isFoul() {
		return true;
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}
}
