package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class DropGFI extends InjuryType {

	public DropGFI() {
		super("dropGfi", false, SendToBoxReason.GFI_FAIL);
	}

}
