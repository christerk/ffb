package com.fumbbl.ffb.server.injury.injuryType.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.common.CrowdPush;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeCrowd;

@RulesCollection(Rules.COMMON)
public class InjuryTypeCrowdPush extends InjuryTypeCrowd<CrowdPush> {
	public InjuryTypeCrowdPush() {
		super(new CrowdPush());
	}
}
