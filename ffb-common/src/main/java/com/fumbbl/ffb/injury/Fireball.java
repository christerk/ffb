package com.fumbbl.ffb.injury;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SendToBoxReason;

@RulesCollection(Rules.COMMON)
public class Fireball extends InjuryType {

	public Fireball() {
		super("fireball", false, SendToBoxReason.FIREBALL);
	}

}
