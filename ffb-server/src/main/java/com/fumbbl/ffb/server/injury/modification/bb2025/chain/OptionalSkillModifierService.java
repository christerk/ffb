package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.CommonPropertyValue;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.mechanics.InjuryMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.ISkillProperty;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.model.skill.SkillUsageType;
import com.fumbbl.ffb.modifiers.IRegistrationAwareModifier;
import com.fumbbl.ffb.server.GameState;

import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * BB2025: regular skills the coach owning them can choose to be asked for in the skill settings. Their modifiers are
 * excluded from the base evaluation of the injury types and offered as chain modifications instead. Without injury
 * modification chains or with the skill set to be used automatically nothing changes.
 */
public class OptionalSkillModifierService {

	private static final Map<ISkillProperty, CommonProperty> SETTINGS = new LinkedHashMap<>();

	private static final Set<SkillUsageType> LIMITED_USAGE =
		EnumSet.of(SkillUsageType.ONCE_PER_DRIVE, SkillUsageType.ONCE_PER_HALF, SkillUsageType.ONCE_PER_GAME);

	static {
		SETTINGS.put(NamedProperties.affectsEitherArmourOrInjuryOnBlock, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		SETTINGS.put(NamedProperties.reducesArmourToFixedValue, CommonProperty.SETTING_OPTIONAL_CLAWS);
		SETTINGS.put(NamedProperties.affectsEitherArmourOrInjuryOnFoul, CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER);
		SETTINGS.put(NamedProperties.affectsEitherArmourOrInjuryWithPartner, CommonProperty.SETTING_OPTIONAL_SNEAKY_PAIR);
		SETTINGS.put(NamedProperties.affectsEitherArmourOrInjuryOnTtm, CommonProperty.SETTING_OPTIONAL_LETHAL_FLIGHT);
		SETTINGS.put(NamedProperties.affectsEitherArmourOrInjuryOnDodge, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		SETTINGS.put(NamedProperties.affectsEitherArmourOrInjuryOnJump, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
	}

	/**
	 * Only an explicit "ask" makes a skill optional. A missing or unknown setting, e.g. from a client that does not
	 * enforce the skill settings dialog, keeps the skill applied automatically. Mighty Blow is also optional while the
	 * owner has an unused skill limited to once per drive, half or game that can modify the same armour rolls, so the
	 * coach can decide which one to spend.
	 *
	 * @param owner the player having the skill, whose coach's setting decides
	 */
	public boolean isOptional(GameState gameState, Player<?> owner, Skill skill) {
		if (gameState == null || owner == null || skill == null || !usesChains(gameState.getGame())) {
			return false;
		}
		Game game = gameState.getGame();
		boolean home = game.getTeamHome().hasPlayer(owner);
		if (!home && !game.getTeamAway().hasPlayer(owner)) {
			return false;
		}
		return SETTINGS.entrySet().stream()
			.anyMatch(entry -> skill.hasSkillProperty(entry.getKey())
				&& CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK.equals(gameState.getGameplaySetting(home, entry.getValue())))
			|| isMightyBlowWithLimitedArmourSkill(owner, skill);
	}

	private boolean isMightyBlowWithLimitedArmourSkill(Player<?> owner, Skill skill) {
		if (!skill.hasSkillProperty(NamedProperties.affectsEitherArmourOrInjuryOnBlock)) {
			return false;
		}
		InjuryModificationCandidateService candidateService = new InjuryModificationCandidateService();
		List<ChainableInjuryModification> mightyBlow = candidateService.modifications(skill);
		return owner.getSkillsIncludingTemporaryOnes().stream()
			.filter(other -> other != skill && LIMITED_USAGE.contains(other.getSkillUsageType()) && !owner.isUsed(other))
			.flatMap(other -> candidateService.modifications(other).stream())
			.anyMatch(modification -> modification.ownerSide() == OwnerSide.ATTACKER
				&& modification.phases().contains(InjuryPhase.ARMOUR)
				&& mightyBlow.stream().anyMatch(modification::sharesInjuryTypeWith));
	}

	public boolean isOptional(GameState gameState, Player<?> owner, IRegistrationAwareModifier modifier) {
		return modifier != null && isOptional(gameState, owner, modifier.getRegisteredTo());
	}

	/**
	 * Removes the modifiers of the owner's optional skills from the given base modifiers.
	 */
	public <T extends IRegistrationAwareModifier> void removeOptional(GameState gameState, Player<?> owner,
		Collection<T> modifiers) {
		if (modifiers != null) {
			modifiers.removeIf(modifier -> isOptional(gameState, owner, modifier));
		}
	}

	/**
	 * The skill unless it is optional, for injury types that apply a skill's modifiers directly.
	 */
	public Optional<Skill> unlessOptional(GameState gameState, Player<?> owner, Skill skill) {
		return Optional.ofNullable(skill).filter(present -> !isOptional(gameState, owner, present));
	}

	private boolean usesChains(Game game) {
		InjuryMechanic mechanic =
			(InjuryMechanic) game.getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.INJURY.name());
		return mechanic != null && mechanic.usesInjuryModificationChains();
	}
}
