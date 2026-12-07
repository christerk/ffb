package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2016)
public class Lightning extends InjuryType {

	public Lightning() {
		super("lightning", false, SendToBoxReason.LIGHTNING);
	}

}
