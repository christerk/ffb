package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2016)
@RulesCollection(Rules.BB2020)
public class PilingOnKnockedOut extends InjuryType {

	public PilingOnKnockedOut() {
		super("pilingOnKnockedOut", false, SendToBoxReason.KO_ON_PILING_ON);
	}

	@Override
	public boolean canUseApo() {
		return false;
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
