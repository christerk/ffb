package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.BB2020)
@RulesCollection(Rules.BB2025)
public class KegHit extends InjuryType {
	public KegHit() {
		super("kegHit", false, SendToBoxReason.THROWN_KEG);
	}
}
