package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.bb2025.DropJumpForSpp;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;

@RulesCollection(Rules.BB2025)
public class InjuryTypeDropJumpForSpp extends AbstractInjuryTypeArmBar<DropJumpForSpp> {

	/**
	 * Only used when restoring from json, which restores the Arm Bar player as well.
	 */
	public InjuryTypeDropJumpForSpp() {
		this(null, false);
	}

	public InjuryTypeDropJumpForSpp(Player<?> armBarPlayer, boolean armBarChosen) {
		super(new DropJumpForSpp(), NamedProperties.affectsEitherArmourOrInjuryOnJump, armBarPlayer, armBarChosen);
	}
}
