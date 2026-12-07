package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2016)
@RulesCollection(Rules.BB2020)
public class KTMInjury extends InjuryType {

	public KTMInjury() {
		super("ktmInjury", false, SendToBoxReason.KICKED);
	}

}
