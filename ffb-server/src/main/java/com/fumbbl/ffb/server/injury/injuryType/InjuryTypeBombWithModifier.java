package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.Bomb;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class InjuryTypeBombWithModifier extends AbstractInjuryTypeBombWithModifier<Bomb> {

	public InjuryTypeBombWithModifier() {
		super(new Bomb());
	}
}