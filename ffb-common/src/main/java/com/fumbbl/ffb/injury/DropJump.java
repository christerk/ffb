package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class DropJump extends InjuryType {

	public DropJump() {
		super("dropLeap", false, SendToBoxReason.JUMP_FAIL);
	}

}
