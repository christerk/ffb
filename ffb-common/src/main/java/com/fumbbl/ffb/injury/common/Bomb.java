package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class Bomb extends InjuryType {

	public Bomb() {
		super("bomb", false, SendToBoxReason.BOMB);
	}

	@Override
	public boolean isBomb() {
		return true;
	}

}
