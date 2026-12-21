package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.CommonPropertyValue;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.mechanics.InjuryMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.ISkillProperty;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.modifiers.IRegistrationAwareModifier;
import com.fumbbl.ffb.server.GameState;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * BB2025: regular skills the coach owning them can choose to be asked for in the skill settings. Their modifiers are
 * excluded from the base evaluation of the injury types and offered as chain modifications instead. Without injury
 * modification chains or with the skill set to be used automatically nothing changes. A Sneaky Pair shares the setting
 * of Dirty Player on fouls and has its own setting for stabs.
 */
public class OptionalSkillModifierService {

	private static final Map<ISkillProperty, CommonProperty> SETTINGS = new LinkedHashMap<>();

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
	 * Only an explicit "ask" makes a skill optional, the variants asking on armour rolls only need the phase. A missing or unknown setting, e.g. from a client that does not
	 * enforce the skill settings dialog, keeps the skill applied automatically. Automatic Mighty Blow, Dirty Player and
	 * A Sneaky Pair may still be offered on the armour roll, see {@link AutomaticModifierArmourChoiceService}.
	 *
	 * @param owner the player having the skill, whose coach's setting decides
	 */
	public boolean isOptional(GameState gameState, Player<?> owner, Skill skill) {
		return isOptional(gameState, owner, skill, null);
	}

	/**
	 * @param injuryType the injury type the skill would modify, needed for skills whose setting depends on it
	 * @see #isOptional(GameState, Player, Skill)
	 */
	public boolean isOptional(GameState gameState, Player<?> owner, Skill skill, InjuryType injuryType) {
		return isOptional(gameState, owner, skill, injuryType, null, null);
	}

	/**
	 * Besides "ask", a setting may ask only on the armour roll, or only on an armour roll rolled as a double. The
	 * skill is then applied automatically on the injury roll, resp. on any other armour roll.
	 *
	 * @param phase      the roll the skill would modify, without it only "ask" makes the skill optional
	 * @param armourRoll the armour roll of the injury
	 * @see #isOptional(GameState, Player, Skill)
	 */
	public boolean isOptional(GameState gameState, Player<?> owner, Skill skill, InjuryType injuryType,
		InjuryPhase phase, int[] armourRoll) {
		if (gameState == null || owner == null || skill == null || !usesChains(gameState.getGame())) {
			return false;
		}
		Game game = gameState.getGame();
		boolean home = game.getTeamHome().hasPlayer(owner);
		if (!home && !game.getTeamAway().hasPlayer(owner)) {
			return false;
		}
		return SETTINGS.keySet().stream()
			.filter(skill::hasSkillProperty)
			.map(property -> setting(property, injuryType))
			.anyMatch(setting -> setting != null && asks(gameState.getGameplaySetting(home, setting), phase, armourRoll));
	}

	private boolean asks(String value, InjuryPhase phase, int[] armourRoll) {
		if (CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK.equals(value)) {
			return true;
		}
		if (phase != InjuryPhase.ARMOUR) {
			return false;
		}
		if (CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK_ARMOUR_BREAK.equals(value)) {
			return true;
		}
		return CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK_ARMOUR_BREAK_ON_DOUBLE.equals(value)
			&& armourRoll != null && armourRoll.length == 2 && armourRoll[0] == armourRoll[1];
	}

	public boolean isOptional(GameState gameState, Player<?> owner, IRegistrationAwareModifier modifier) {
		return isOptional(gameState, owner, modifier, null);
	}

	public boolean isOptional(GameState gameState, Player<?> owner, IRegistrationAwareModifier modifier,
		InjuryType injuryType) {
		return modifier != null && isOptional(gameState, owner, modifier.getRegisteredTo(), injuryType);
	}

	/**
	 * Removes the modifiers of the owner's optional skills from the given base modifiers.
	 */
	public <T extends IRegistrationAwareModifier> void removeOptional(GameState gameState, Player<?> owner,
		Collection<T> modifiers) {
		removeOptional(gameState, owner, modifiers, null);
	}

	/**
	 * Removes the modifiers of the owner's optional skills from the given base modifiers of the injury type.
	 */
	public <T extends IRegistrationAwareModifier> void removeOptional(GameState gameState, Player<?> owner,
		Collection<T> modifiers, InjuryType injuryType) {
		removeOptional(gameState, owner, modifiers, injuryType, null, null);
	}

	/**
	 * Removes the modifiers of the owner's optional skills from the given base modifiers of the roll.
	 *
	 * @see #isOptional(GameState, Player, Skill, InjuryType, InjuryPhase, int[])
	 */
	public <T extends IRegistrationAwareModifier> void removeOptional(GameState gameState, Player<?> owner,
		Collection<T> modifiers, InjuryType injuryType, InjuryPhase phase, int[] armourRoll) {
		if (modifiers != null) {
			modifiers.removeIf(modifier -> modifier != null
				&& isOptional(gameState, owner, modifier.getRegisteredTo(), injuryType, phase, armourRoll));
		}
	}

	/**
	 * A Sneaky Pair uses the setting of Dirty Player on fouls and its own setting on stabs, it has none elsewhere.
	 */
	private CommonProperty setting(ISkillProperty property, InjuryType injuryType) {
		if (property != NamedProperties.affectsEitherArmourOrInjuryWithPartner) {
			return SETTINGS.get(property);
		}
		if (injuryType == null) {
			return null;
		}
		if (injuryType.isFoul()) {
			return CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER;
		}
		return injuryType.isStab() ? CommonProperty.SETTING_OPTIONAL_SNEAKY_PAIR : null;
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
