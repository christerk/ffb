package com.fumbbl.ffb.server.injury.injuryType.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.mixed.TrapDoorFallForSpp;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeCrowd;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class InjuryTypeTrapDoorFallForSpp extends InjuryTypeCrowd<TrapDoorFallForSpp> {
	public InjuryTypeTrapDoorFallForSpp() {
		super(new TrapDoorFallForSpp());
	}
}
