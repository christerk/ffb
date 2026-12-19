package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.UtilGameOption;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.GameState;

import java.util.Collection;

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
}
