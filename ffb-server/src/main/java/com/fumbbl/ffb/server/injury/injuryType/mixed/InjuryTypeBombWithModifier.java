package com.fumbbl.ffb.server.injury.injuryType.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.common.Bomb;
import com.fumbbl.ffb.server.injury.injuryType.AbstractInjuryTypeBombWithModifier;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class InjuryTypeBombWithModifier extends AbstractInjuryTypeBombWithModifier<Bomb> {

	public InjuryTypeBombWithModifier() {
		super(new Bomb());
	}
}