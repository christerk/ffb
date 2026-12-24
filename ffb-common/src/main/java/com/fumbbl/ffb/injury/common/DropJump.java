package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class DropJump extends InjuryType {

	public DropJump() {
		super("dropLeap", false, SendToBoxReason.JUMP_FAIL);
	}

}
