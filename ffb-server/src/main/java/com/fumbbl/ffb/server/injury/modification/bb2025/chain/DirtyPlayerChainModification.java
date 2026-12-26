package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.common.FoulWithChainsaw;
import com.fumbbl.ffb.injury.mixed.FoulForSpp;
import com.fumbbl.ffb.injury.mixed.FoulForSppWithChainsaw;

import java.util.Arrays;
import java.util.HashSet;

/**
 * BB2025 Dirty Player when its coach chose to be asked for it: +1 to the armour or the injury roll of a foul.
 */
public class DirtyPlayerChainModification extends OptionalSkillChainModification {

	public DirtyPlayerChainModification() {
		super(new HashSet<>(Arrays.<Class<? extends InjuryType>>asList(Foul.class, FoulForSpp.class,
			FoulWithChainsaw.class, FoulForSppWithChainsaw.class)));
	}
}
