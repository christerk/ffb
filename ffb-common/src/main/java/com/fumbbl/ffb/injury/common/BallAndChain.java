package com.fumbbl.ffb.injury.common;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Player;

@RulesCollection(Rules.COMMON)
public class BallAndChain extends InjuryType {

	public BallAndChain() {
		super("ballAndChain", false, SendToBoxReason.BALL_AND_CHAIN);
	}

	@Override
	public void reportInjuryString(StringBuilder string, Player<?> attacker, Player<?> defender) {
		string.append(defender.getName());
		string.append(" is at least knocked out by ");
		string.append(defender.getPlayerGender().getGenitive());
		string.append(" own Ball & Chain.");
	}

	@Override
	public boolean isBlock() {
		return true;
	}
}
