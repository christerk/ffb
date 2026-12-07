package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.CrowdPush;

@RulesCollection(Rules.COMMON)
public class InjuryTypeCrowdPush extends InjuryTypeCrowd<CrowdPush> {
	public InjuryTypeCrowdPush() {
		super(new CrowdPush());
	}
}
