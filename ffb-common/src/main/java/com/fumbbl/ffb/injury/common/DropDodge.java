package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class DropDodge extends InjuryType {

	public DropDodge() {
		super("dropDodge", false, SendToBoxReason.DODGE_FAIL);
	}

}
