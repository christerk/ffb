package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.bb2025.DropDodgeForSpp;
import com.fumbbl.ffb.injury.common.DropJump;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.modifiers.InjuryModifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * BB2025 Arm Bar when its coach chose to be asked for it: +1 to the armour or the injury roll of a player falling after a
 * failed dodge or jump. The modifiers never apply via their context, the eligible player is determined by the
 * injury type.
 */
public class ArmBarChainModification extends OptionalSkillChainModification {

	public ArmBarChainModification() {
		super(new HashSet<>(Arrays.<Class<? extends InjuryType>>asList(DropDodgeForSpp.class, DropJump.class)));
	}

	@Override
	protected boolean isAllowed(InjuryChainContext context, InjuryNode node, InjuryPhase phase, Player<?> owner,
		Player<?> defender) {
		return context.getTypeServer().optionalSkillAttacker(context.getGameState(), defender, context.getFromCoordinate())
			.filter(owner::equals).isPresent();
	}

	@Override
	protected List<ArmorModifier> armourModifiers(InjuryChainContext context, InjuryNode node, Player<?> owner,
		Player<?> defender) {
		return new ArrayList<>(getSkill().getArmorModifiers());
	}

	@Override
	protected List<InjuryModifier> injuryModifiers(InjuryChainContext context, InjuryNode node, Player<?> owner,
		Player<?> defender) {
		return new ArrayList<>(getSkill().getInjuryModifiers());
	}
}
