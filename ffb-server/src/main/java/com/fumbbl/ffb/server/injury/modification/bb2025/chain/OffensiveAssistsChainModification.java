package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.common.FoulWithChainsaw;
import com.fumbbl.ffb.injury.mixed.FoulForSpp;
import com.fumbbl.ffb.injury.mixed.FoulForSppWithChainsaw;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.server.util.bb2025.FoulAssistService;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * BB2025 offensive assists of a foul when the fouling coach chose to be asked for them. The base evaluation then only
 * contains the defensive assists, applying this replaces them with offensive minus defensive assists.
 */
public class OffensiveAssistsChainModification extends ChainableInjuryModification {

	private final FoulAssistService foulAssistService = new FoulAssistService();

	public OffensiveAssistsChainModification() {
		super(new HashSet<>(Arrays.<Class<? extends InjuryType>>asList(Foul.class, FoulForSpp.class,
			FoulWithChainsaw.class, FoulForSppWithChainsaw.class)));
	}

	@Override
	public Set<InjuryPhase> phases() {
		return EnumSet.of(InjuryPhase.ARMOUR);
	}

	@Override
	public ModificationEffect effect() {
		return ModificationEffect.MODIFIER;
	}

	@Override
	public boolean isPlayerSkill() {
		return false;
	}

	@Override
	public boolean isApplicable(InjuryChainContext context, InjuryNode node, InjuryPhase phase, String ownerId,
		EligibilityMode mode) {
		Game game = context.getGame();
		Player<?> attacker = game.getPlayerById(ownerId);
		Player<?> defender = context.getDefender(node);
		return attacker != null && defender != null && ownerId.equals(node.getContext().fAttackerId)
			&& isArmourRolled(node) && !node.getContext().isArmorBroken() && !armourModifiersBlocked(context, node)
			&& foulAssistService.isOptional(context.getGameState(), attacker)
			&& foulAssistService.findOffensiveAssists(game, attacker, defender) > 0;
	}

	@Override
	public void apply(InjuryChainContext context, InjuryNode child, InjuryPhase phase, String ownerId) {
		Game game = context.getGame();
		InjuryNode parent = context.getTree().getNode(child.getParentId());
		Arrays.stream(parentContext(context, child).getArmorModifiers())
			.filter(ArmorModifier::isFoulAssistModifier)
			.forEach(child.getRemovedArmourModifiers()::add);
		child.getSkillArmourModifiers().addAll(foulAssistService.allAssistModifiers(game, game.getPlayerById(ownerId),
			context.getDefender(parent)));
	}

	/**
	 * The new armour roll already lists the assists.
	 */
	@Override
	public SkillUse skillUse(InjuryPhase phase) {
		return null;
	}
}
