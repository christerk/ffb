package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.COMMON)
public class TTMLanding extends InjuryType {

	public TTMLanding() {
		super("ttmLanding", false, SendToBoxReason.LANDING_FAIL);
	}

}
