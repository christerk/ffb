package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.model.Player;

import java.util.Collections;

/**
 * BB2025 Mighty Blow when its coach chose to be asked for it: +1 to the armour or the injury roll of a block.
 */
public class MightyBlowChainModification extends OptionalSkillChainModification {

	public MightyBlowChainModification() {
		super(Collections.singleton(Block.class));
	}

	@Override
	protected boolean isAllowed(InjuryChainContext context, InjuryNode node, InjuryPhase phase, Player<?> owner,
		Player<?> defender) {
		return isAllowedForBlock(context, node, phase, owner, defender);
	}
}
