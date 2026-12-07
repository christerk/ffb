package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Player;

@RulesCollection(Rules.COMMON)
public class KTMCrowd extends InjuryType {

	public KTMCrowd() {
		super("ktmCrowd", false, SendToBoxReason.CROWD_KICKED);
	}

	@Override
	public void reportInjuryString(StringBuilder string, Player<?> attacker, Player<?> defender) {
		string.append(defender.getName());
		string.append(" is kicked into the crowd and is knocked out.");
	}
}
