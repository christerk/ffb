package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.bb2025.BombForSpp;
import com.fumbbl.ffb.server.injury.injuryType.AbstractInjuryTypeBombWithModifier;

@RulesCollection(Rules.BB2025)
public class InjuryTypeBombWithModifierForSpp extends AbstractInjuryTypeBombWithModifier<BombForSpp> {

	public InjuryTypeBombWithModifierForSpp() {
		super(new BombForSpp());
	}

}