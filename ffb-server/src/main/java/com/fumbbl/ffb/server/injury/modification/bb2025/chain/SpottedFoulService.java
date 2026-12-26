package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.UtilGameOption;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.skill.bb2025.SneakyGit;
import com.fumbbl.ffb.util.UtilCards;

import java.util.function.BooleanSupplier;

/**
 * BB2025 referee rule: whether the dice of a foul are spotted by the referee. Shared by {@code StepReferee} (via the
 * Sneaky Git behaviour) and the injury chain so both cannot diverge.
 * <p>
 * The chain asks for the armour and the injury part separately: armour decisions are taken before the injury roll is
 * revealed, so they must not depend on it.
 */
public class SpottedFoulService {

	/**
	 * The referee decision on the final result: a spotted armour or injury roll.
	 */
	public boolean spottedByDice(Game game, InjuryContext injuryContext, boolean attackerHasSneakyGit) {
		return armourRollSpotted(game, injuryContext, () -> attackerHasSneakyGit) || injuryRollSpotted(injuryContext);
	}

	/**
	 * Whether the armour roll of a foul gets the fouler sent off, considering Sneaky Git of the context's attacker and
	 * Under Scrutiny of the fouling team. Ignores the injury roll.
	 */
	public boolean foulSpottedByArmour(GameState gameState, InjuryContext injuryContext) {
		Game game = gameState.getGame();
		return isFoul(injuryContext) && (armourRollSpotted(game, injuryContext,
			() -> hasSneakyGit(game, game.getPlayerById(injuryContext.fAttackerId)))
			|| armourBrokenUnderScrutiny(gameState, injuryContext));
	}

	/**
	 * Under Scrutiny: the referee spots every foul of the attacker's team that breaks the armour.
	 */
	public boolean armourBrokenUnderScrutiny(GameState gameState, InjuryContext injuryContext) {
		if (!injuryContext.isArmorBroken()) {
			return false;
		}
		Player<?> attacker = gameState.getGame().getPlayerById(injuryContext.fAttackerId);
		return attacker != null && gameState.getPrayerState().isUnderScrutiny(attacker.getTeam());
	}

	/**
	 * Whether the injury roll of a foul gets the fouler sent off.
	 */
	public boolean foulSpottedByInjury(InjuryContext injuryContext) {
		return isFoul(injuryContext) && injuryRollSpotted(injuryContext);
	}

	/**
	 * A double on the armour roll. Sneaky Git only protects while the armour holds, unless Sneaky Git is banned on a
	 * double anyway. Sneaky Git is only looked up when it matters.
	 */
	private boolean armourRollSpotted(Game game, InjuryContext injuryContext, BooleanSupplier attackerHasSneakyGit) {
		int[] armorRoll = injuryContext.getArmorRoll();
		if (game.isActive(NamedProperties.foulBreaksArmourWithoutRoll) || armorRoll == null
			|| armorRoll[0] != armorRoll[1]) {
			return false;
		}
		return injuryContext.isArmorBroken() || !attackerHasSneakyGit.getAsBoolean()
			|| UtilGameOption.isOptionEnabled(game, GameOptionId.SNEAKY_GIT_BAN_TO_KO);
	}

	/**
	 * A double on the injury roll, only rolled when the armour is broken.
	 */
	private boolean injuryRollSpotted(InjuryContext injuryContext) {
		int[] injuryRoll = injuryContext.getInjuryRoll();
		return injuryContext.isArmorBroken() && injuryRoll != null && injuryRoll[0] == injuryRoll[1];
	}

	private boolean isFoul(InjuryContext injuryContext) {
		InjuryType injuryType = injuryContext.fInjuryType;
		return injuryType != null && injuryType.isFoul();
	}

	private boolean hasSneakyGit(Game game, Player<?> attacker) {
		if (attacker == null) {
			return false;
		}
		SkillFactory skillFactory = game.getFactory(FactoryType.Factory.SKILL);
		Skill sneakyGit = skillFactory.forClass(SneakyGit.class);
		return sneakyGit != null && UtilCards.hasSkill(attacker, sneakyGit);
	}
}
