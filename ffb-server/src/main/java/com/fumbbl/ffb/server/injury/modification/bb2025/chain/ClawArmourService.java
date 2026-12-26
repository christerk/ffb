package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.UtilGameOption;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.GameState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * BB2025: Claws on an armour roll, shared by the block armour roll and the evaluation of injury chain nodes. Claws is
 * tried alone first. If that does not break the armour, the other modifiers are added to Claws, or with
 * {@code CLAW_DOES_NOT_STACK} tried without Claws. The context keeps the armour modifiers of the result.
 */
public class ClawArmourService {

	/**
	 * Replaces the armour modifiers of the context.
	 *
	 * @param others   the other armour modifiers, without Claws
	 * @param chainsaw whether a chainsaw is involved: then the other modifiers are kept if nothing breaks the armour,
	 *                 otherwise Claws is kept so the log shows it as used
	 * @return whether the armour is broken
	 */
	public boolean isArmourBroken(GameState gameState, DiceInterpreter diceInterpreter, InjuryContext injuryContext,
		ArmorModifier claws, Collection<ArmorModifier> others, boolean chainsaw) {
		injuryContext.clearArmorModifiers();
		injuryContext.addArmorModifier(claws);
		if (diceInterpreter.isArmourBroken(gameState, injuryContext)) {
			return true;
		}
		if (!UtilGameOption.isOptionEnabled(gameState.getGame(), GameOptionId.CLAW_DOES_NOT_STACK)) {
			injuryContext.addArmorModifiers(others);
			return diceInterpreter.isArmourBroken(gameState, injuryContext);
		}
		injuryContext.clearArmorModifiers();
		injuryContext.addArmorModifiers(others);
		if (diceInterpreter.isArmourBroken(gameState, injuryContext)) {
			return true;
		}
		if (!chainsaw) {
			injuryContext.clearArmorModifiers();
			injuryContext.addArmorModifier(claws);
		}
		return false;
	}

	/**
	 * Claws against a player with a chainsaw: the chainsaw modifiers count as other modifiers. Mighty Blow is only added
	 * when the armour is not broken without it, so it stays available for the injury roll.
	 *
	 * @param others            the other armour modifiers, without Claws and the chainsaw modifiers
	 * @param chainsawModifiers the armour modifiers of the chainsaw
	 * @return whether the armour is broken
	 */
	public boolean isArmourBrokenWithChainsaw(GameState gameState, DiceInterpreter diceInterpreter,
		InjuryContext injuryContext, ArmorModifier claws, Collection<ArmorModifier> others,
		Collection<ArmorModifier> chainsawModifiers) {
		List<ArmorModifier> withoutMightyBlow = others.stream()
			.filter(modifier -> !isMightyBlow(modifier))
			.collect(Collectors.toCollection(ArrayList::new));
		withoutMightyBlow.addAll(chainsawModifiers);
		if (isArmourBroken(gameState, diceInterpreter, injuryContext, claws, withoutMightyBlow, true)) {
			return true;
		}
		Optional<ArmorModifier> mightyBlow = others.stream().filter(this::isMightyBlow).findFirst();
		if (!mightyBlow.isPresent()) {
			return false;
		}
		List<ArmorModifier> withMightyBlow = new ArrayList<>(withoutMightyBlow);
		withMightyBlow.add(mightyBlow.get());
		return isArmourBroken(gameState, diceInterpreter, injuryContext, claws, withMightyBlow, true);
	}

	private boolean isMightyBlow(ArmorModifier modifier) {
		return modifier.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnBlock);
	}
}
