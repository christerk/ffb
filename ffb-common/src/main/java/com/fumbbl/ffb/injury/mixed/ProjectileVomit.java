package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class ProjectileVomit extends InjuryType {

	public ProjectileVomit() {
		super("projectileVomit", false, SendToBoxReason.PROJECTILE_VOMIT);
	}

	@Override
	public boolean isVomitLike() {
		return true;
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}
}
