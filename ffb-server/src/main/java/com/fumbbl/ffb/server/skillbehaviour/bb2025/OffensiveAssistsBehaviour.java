package com.fumbbl.ffb.server.skillbehaviour.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.OffensiveAssistsChainModification;
import com.fumbbl.ffb.server.model.SkillBehaviour;
import com.fumbbl.ffb.skill.bb2025.OffensiveAssists;

@RulesCollection(RulesCollection.Rules.BB2025)
public class OffensiveAssistsBehaviour extends SkillBehaviour<OffensiveAssists> {

	public OffensiveAssistsBehaviour() {
		super();
		registerModifier(new OffensiveAssistsChainModification());
	}
}
