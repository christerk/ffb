package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Player;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class TrapDoorFallForSpp extends InjuryType {

	public TrapDoorFallForSpp() {
		super("trapdoorFallForSpp", true, SendToBoxReason.TRAP_DOOR_FALL);
	}

	@Override
	public boolean canApoKoIntoStun() {
		return false;
	}

	@Override
	public boolean fallingDownCausesTurnover() {
		return false;
	}

	@Override
	public void reportInjuryString(StringBuilder string, Player<?> attacker, Player<?> defender) {
		string.append(defender.getName());
		string.append("  is injured by the fall.");
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}
}
