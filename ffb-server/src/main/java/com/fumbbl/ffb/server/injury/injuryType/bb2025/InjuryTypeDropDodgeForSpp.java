package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.bb2025.DropDodgeForSpp;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;

@RulesCollection(Rules.BB2025)
public class InjuryTypeDropDodgeForSpp extends AbstractInjuryTypeArmBar<DropDodgeForSpp> {

	/**
	 * Only used when restoring from json, which restores the Arm Bar player as well.
	 */
	public InjuryTypeDropDodgeForSpp() {
		this(null, false);
	}

	public InjuryTypeDropDodgeForSpp(Player<?> armBarPlayer, boolean armBarChosen) {
		super(new DropDodgeForSpp(), NamedProperties.affectsEitherArmourOrInjuryOnDodge, armBarPlayer, armBarChosen);
	}
}
