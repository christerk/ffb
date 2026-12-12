package com.fumbbl.ffb.skill.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SkillCategory;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;


/**
 * When this player performs a Throw Team-mate Action, one of the Scatter rolls
 * for the thrown player may be re-rolled, this has to be decided as soon as the
 * roll is made. If the result of the throw is a Superb Throw then the coach may
 * choose that the thrown player only Scatters twice before landing instead of
 * three times.
 * A player without the Throw Team-mate Trait cannot have this Skill.
 */
@RulesCollection(Rules.BB2025)
public class Bullseye extends Skill {

	public Bullseye() {
		super("Bullseye", SkillCategory.STRENGTH);
	}

	@Override
	public void postConstruct() {
		registerProperty(NamedProperties.canReRollTtmScatter);
		registerProperty(NamedProperties.reducesTtmScatterOnSuperbThrow);
	}

	@Override
	public boolean canBeAssignedTo(Player<?> player) {
		return player.hasSkillProperty(NamedProperties.canThrowTeamMates);
	}

}