package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class DropDodge extends InjuryType {

	public DropDodge() {
		super("dropDodge", false, SendToBoxReason.DODGE_FAIL);
	}

}
