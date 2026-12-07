package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.CrowdPushForSpp;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class InjuryTypeCrowdPushForSpp extends InjuryTypeCrowd<CrowdPushForSpp> {
	public InjuryTypeCrowdPushForSpp() {
		super(new CrowdPushForSpp());
	}
}
