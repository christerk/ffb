package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class Bomb extends InjuryType {

	public Bomb() {
		super("bomb", false, SendToBoxReason.BOMB);
	}

}
