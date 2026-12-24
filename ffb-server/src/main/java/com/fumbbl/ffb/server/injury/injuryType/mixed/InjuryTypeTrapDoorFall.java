package com.fumbbl.ffb.server.injury.injuryType.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.mixed.TrapDoorFall;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeCrowd;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class InjuryTypeTrapDoorFall extends InjuryTypeCrowd<TrapDoorFall> {
	public InjuryTypeTrapDoorFall() {
		super(new TrapDoorFall());
	}
}
