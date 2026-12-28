package com.fumbbl.ffb.skill.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.SkillCategory;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;

/**
 * Not an actual skill and never owned by a player: represents the offensive assists of a foul, so they can be offered,
 * selected and reported together with the skills modifying the armour roll.
 */
@RulesCollection(Rules.BB2025)
public class OffensiveAssists extends Skill {

	public OffensiveAssists() {
		super("Offensive Assists", SkillCategory.TRAIT);
	}

	@Override
	public void postConstruct() {
		registerProperty(NamedProperties.appliesOffensiveFoulAssists);
	}

	@Override
	public boolean eligible() {
		return false;
	}
}
