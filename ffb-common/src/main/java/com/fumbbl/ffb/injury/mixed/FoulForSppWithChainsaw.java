package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class FoulForSppWithChainsaw extends FoulForSpp {

	public FoulForSppWithChainsaw() {
		super("foulForSppWithChainsaw");
	}

	@Override
	public boolean isChainsaw() {
		return true;
	}

}
