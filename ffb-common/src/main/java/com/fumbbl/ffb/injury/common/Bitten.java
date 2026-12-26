package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Player;

@RulesCollection(Rules.COMMON)
public class Bitten extends InjuryType {

	public Bitten() {
		super("bitten", false, SendToBoxReason.BITTEN);
	}

	@Override
	public void reportInjuryString(StringBuilder string, Player<?> attacker, Player<?> defender) {
		string.append(attacker.getName());
		string.append(" bites ");
		string.append(defender.getName());
	}

}
