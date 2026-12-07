package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class KTMFumbleInjury extends InjuryType {

	public KTMFumbleInjury() {
		super("ktmFumbleInjury", false, SendToBoxReason.KICKED);
	}

	@Override
	public boolean canApoKoIntoStun() {
		return false;
	}
}
