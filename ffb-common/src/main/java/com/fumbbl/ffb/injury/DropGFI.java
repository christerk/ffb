package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class DropGFI extends InjuryType {

	public DropGFI() {
		super("dropGfi", false, SendToBoxReason.GFI_FAIL);
	}

}
