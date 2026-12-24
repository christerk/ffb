package com.fumbbl.ffb.server.injury.injuryType.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.mixed.CrowdPushForSpp;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeCrowd;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class InjuryTypeCrowdPushForSpp extends InjuryTypeCrowd<CrowdPushForSpp> {
	public InjuryTypeCrowdPushForSpp() {
		super(new CrowdPushForSpp());
	}
}
