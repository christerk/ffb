package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.bb2025.StabForSpp;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.common.FoulWithChainsaw;
import com.fumbbl.ffb.injury.common.Stab;
import com.fumbbl.ffb.injury.mixed.FoulForSpp;
import com.fumbbl.ffb.injury.mixed.FoulForSppWithChainsaw;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeStab;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeStabForSpp;

import java.util.Arrays;
import java.util.HashSet;

/**
 * BB2025 A Sneaky Pair when its coach chose to be asked for it: +1 to the armour or the injury roll of a foul or stab if
 * the partner marks the defender.
 */
public class SneakyPairChainModification extends OptionalSkillChainModification {

	public SneakyPairChainModification() {
		super(new HashSet<>(Arrays.<Class<? extends InjuryType>>asList(Foul.class, FoulForSpp.class,
			FoulWithChainsaw.class, FoulForSppWithChainsaw.class, Stab.class, StabForSpp.class)));
	}

	@Override
	protected boolean isAllowed(InjuryChainContext context, InjuryNode node, InjuryPhase phase, Player<?> owner,
		Player<?> defender) {
		if (phase != InjuryPhase.INJURY) {
			return true;
		}
		if (context.getTypeServer() instanceof InjuryTypeStab) {
			return ((InjuryTypeStab) context.getTypeServer()).isUseInjuryModifiers();
		}
		if (context.getTypeServer() instanceof InjuryTypeStabForSpp) {
			return ((InjuryTypeStabForSpp) context.getTypeServer()).isUseInjuryModifiers();
		}
		return true;
	}
}
