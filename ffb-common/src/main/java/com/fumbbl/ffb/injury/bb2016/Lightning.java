package com.fumbbl.ffb.injury.bb2016;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2016)
public class Lightning extends InjuryType {

	public Lightning() {
		super("lightning", false, SendToBoxReason.LIGHTNING);
	}

}
