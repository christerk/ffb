package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.BombForSpp;

@RulesCollection(Rules.BB2025)
public class InjuryTypeBombWithModifierForSpp extends AbstractInjuryTypeBombWithModifier<BombForSpp> {

	public InjuryTypeBombWithModifierForSpp() {
		super(new BombForSpp());
	}

}