package com.fumbbl.ffb.injury.mixed;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;
import com.fumbbl.ffb.injury.InjuryType;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class ThenIStartedBlastin extends InjuryType {

	public ThenIStartedBlastin() {
		super("startedBlastin", false, SendToBoxReason.THEN_I_STARTED_BLASTIN);
	}

	@Override
	public boolean isCausedByOpponent() {
		return true;
	}

}
