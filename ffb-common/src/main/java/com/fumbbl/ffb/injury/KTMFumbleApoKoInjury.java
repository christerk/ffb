package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2025)
public class KTMFumbleApoKoInjury extends InjuryType {
	
	public KTMFumbleApoKoInjury() {
		super("ktmFumbleApoKoInjury", false, SendToBoxReason.KICKED);
	}

	@Override
	public boolean canApoKoIntoStun() {
		return true;
	}
}
