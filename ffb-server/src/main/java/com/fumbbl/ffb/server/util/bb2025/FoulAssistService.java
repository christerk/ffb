package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.factory.ArmorModifierFactory;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.mechanics.SkillMechanic;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.modifiers.ArmorModifierContext;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.OptionalSkillModifierService;
import com.fumbbl.ffb.skill.bb2025.OffensiveAssists;
import com.fumbbl.ffb.util.UtilPlayer;

import java.util.Set;

/**
 * BB2025: Determines the assists modifying the armour roll of a foul. Offensive assists are applied automatically
 * unless the fouling coach chose to be asked for them, defensive assists always count.
 */
public class FoulAssistService {

	/**
	 * The assists of the base evaluation, optional offensive assists are offered as chain modification instead.
	 *
	 * @return offensive assists, unless they are optional, minus defensive assists
	 */
	public int findFoulAssists(GameState gameState, Player<?> attacker, Player<?> defender) {
		Game game = gameState.getGame();
		if (isOptional(gameState, attacker)) {
			return -UtilPlayer.findDefensiveFoulAssists(game, attacker, defender);
		}
		return UtilPlayer.findFoulAssists(game, attacker, defender);
	}

	/**
	 * Whether the coach of the attacker is asked for offensive assists.
	 */
	public boolean isOptional(GameState gameState, Player<?> attacker) {
		return new OptionalSkillModifierService().isOptional(gameState, attacker, assistSkill(gameState.getGame()));
	}

	/**
	 * The skill representing offensive assists in injury chains.
	 */
	public OffensiveAssists assistSkill(Game game) {
		SkillFactory skillFactory = game.getFactory(FactoryType.Factory.SKILL);
		return (OffensiveAssists) skillFactory.forClass(OffensiveAssists.class);
	}

	public int findOffensiveAssists(Game game, Player<?> attacker, Player<?> defender) {
		SkillMechanic mechanic =
			(SkillMechanic) game.getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.SKILL.name());
		return UtilPlayer.findOffensiveFoulAssists(game, attacker, defender, mechanic);
	}

	/**
	 * The armour modifiers for offensive minus defensive assists, empty if they cancel each other out.
	 */
	public Set<ArmorModifier> allAssistModifiers(Game game, Player<?> attacker, Player<?> defender) {
		ArmorModifierFactory factory = game.getFactory(FactoryType.Factory.ARMOUR_MODIFIER);
		return factory.getFoulAssist(new ArmorModifierContext(game, attacker, defender, false, true,
			UtilPlayer.findFoulAssists(game, attacker, defender)));
	}
}
