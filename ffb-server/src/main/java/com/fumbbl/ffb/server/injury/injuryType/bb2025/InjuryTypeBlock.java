package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.ArmorModifierFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.modifiers.InjuryModifier;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.UtilGameOption;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.injury.injuryType.ModificationAwareInjuryTypeServer;
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.OptionalSkillModifierService;
import com.fumbbl.ffb.util.UtilCards;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@RulesCollection(Rules.BB2025)
public class InjuryTypeBlock extends ModificationAwareInjuryTypeServer<Block> {
	private Mode mode;
	private boolean allowAttackerChainsaw;

	public InjuryTypeBlock() {
		this(Mode.REGULAR, true);
	}

	public InjuryTypeBlock(Mode mode) {
		this(mode, true);
	}

	public InjuryTypeBlock(Mode mode, boolean allowAttackerChainsaw) {
		super(new Block());
		this.mode = mode;
		this.allowAttackerChainsaw = allowAttackerChainsaw;
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.INJURY_TYPE_SERVER_MODE.addTo(jsonObject, mode.name());
		IServerJsonOption.ALLOW_ATTACKER_CHAINSAW.addTo(jsonObject, allowAttackerChainsaw);
		return jsonObject;
	}

	@Override
	public InjuryTypeBlock initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		String modeName = IServerJsonOption.INJURY_TYPE_SERVER_MODE.getFrom(source, jsonObject);
		if (modeName != null) {
			mode = Mode.valueOf(modeName);
		}
		if (IServerJsonOption.ALLOW_ATTACKER_CHAINSAW.isDefinedIn(jsonObject)) {
			allowAttackerChainsaw = IServerJsonOption.ALLOW_ATTACKER_CHAINSAW.getFrom(source, jsonObject);
		}
		return this;
	}

	@Override
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate, InjuryContext injuryContext) {
		InjuryModifierFactory factory = game.getFactory(FactoryType.Factory.INJURY_MODIFIER);
		injuryContext.setInjuryRoll(diceRoller.rollInjury());
		factory.getNigglingInjuryModifier(pDefender).ifPresent(injuryContext::addInjuryModifier);

		Skill stunty = pDefender.getSkillWithProperty(NamedProperties.isHurtMoreEasily);
		if (stunty != null) {
			injuryContext.addInjuryModifiers(new HashSet<>(stunty.getInjuryModifiers()));
		}
		// do not use injuryModifiers on blocking own team-mate with b&c or for BB2025 USE_ARMOUR_MODIFIERS_ONLY_AGAINST_TEAM_MATES mode
		if (mode != Mode.USE_ARMOUR_MODIFIERS_ONLY_AGAINST_TEAM_MATES && (mode == Mode.USE_MODIFIERS_AGAINST_TEAM_MATES ||
			(mode != Mode.DO_NOT_USE_MODIFIERS && pAttacker.getTeam() != pDefender.getTeam()))) {
			Set<InjuryModifier> injuryModifiers = factory.findInjuryModifiersWithoutNiggling(game, injuryContext, pAttacker,
				pDefender, isStab(), isFoul(), isVomitLike(), isChainsaw());
			new OptionalSkillModifierService().removeOptional(gameState, pAttacker, injuryModifiers);
			injuryContext.addInjuryModifiers(injuryModifiers);
		}

		setInjury(pDefender, gameState, diceRoller, injuryContext);
	}

	@Override
	protected void armourRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate,
		DiceInterpreter diceInterpreter, InjuryContext injuryContext, boolean roll) {
		if (!injuryContext.isArmorBroken()) {

			ArmorModifierFactory armorModifierFactory = game.getFactory(FactoryType.Factory.ARMOUR_MODIFIER);

			boolean skillsStackAgainstChainsaw =
				UtilGameOption.isOptionEnabled(game, GameOptionId.MB_STACKS_AGAINST_CHAINSAW);
			Skill chainsaw = null;
			if (!UtilCards.hasUnusedSkillWithProperty(pDefender, NamedProperties.ignoresArmourModifiersFromSkills)) {
				chainsaw = allowAttackerChainsaw ? pAttacker.getSkillWithProperty(NamedProperties.blocksLikeChainsaw) : null;
				if (chainsaw == null) {
					chainsaw = pDefender.getSkillWithProperty(NamedProperties.blocksLikeChainsaw);
				}
			}

			if (roll) {
				injuryContext.setArmorRoll(diceRoller.rollArmour());
			}
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
			if (chainsaw != null && !skillsStackAgainstChainsaw) {
				chainsaw.getArmorModifiers().forEach(injuryContext::addArmorModifier);
				injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
			} else if (!injuryContext.isArmorBroken() &&
				(mode == Mode.USE_ARMOUR_MODIFIERS_ONLY_AGAINST_TEAM_MATES || mode == Mode.USE_MODIFIERS_AGAINST_TEAM_MATES ||
					(mode != Mode.DO_NOT_USE_MODIFIERS && pAttacker.getTeam() != pDefender.getTeam()))) {
				Set<ArmorModifier> armorModifiers =
					armorModifierFactory.findArmorModifiers(game, pAttacker, pDefender, isStab(),
						isFoul());
				new OptionalSkillModifierService().removeOptional(gameState, pAttacker, armorModifiers);
				if (mode == Mode.USE_ARMOUR_MODIFIERS_ONLY_AGAINST_TEAM_MATES) {
					// BB2025: Only apply Claws and Mighty Blow from attacker
					armorModifiers = armorModifiers.stream()
						.filter(modifier ->
							modifier.isRegisteredToSkillWithProperty(NamedProperties.reducesArmourToFixedValue) ||
								modifier.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnBlock))
						.collect(java.util.stream.Collectors.toSet());
				}
				Optional<ArmorModifier> claw = armorModifiers.stream()
					.filter(modifier -> modifier.isRegisteredToSkillWithProperty(NamedProperties.reducesArmourToFixedValue))
					.findFirst();
				if (claw.isPresent()) {
					injuryContext.addArmorModifier(claw.get());
					injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
					if (!injuryContext.isArmorBroken()) {
						if (UtilGameOption.isOptionEnabled(game, GameOptionId.CLAW_DOES_NOT_STACK)) {
							armorModifiers.remove(claw.get());
							injuryContext.clearArmorModifiers();
							injuryContext.addArmorModifiers(armorModifiers);
							if (chainsaw != null) {
								armorModifiers.addAll(chainsaw.getArmorModifiers());
							}
							injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
							if (!injuryContext.isArmorBroken() && chainsaw == null) {
								// set claw as modifier as it should be displayed as used in the log when there is no stacking to avoid confusion
								injuryContext.clearArmorModifiers();
								injuryContext.addArmorModifier(claw.get());
							}
						} else {
							injuryContext.addArmorModifiers(armorModifiers);
						}
						injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
					}
				} else {
					if (chainsaw != null) {
						armorModifiers.addAll(chainsaw.getArmorModifiers());
					}
					handleChainsawAndMb(injuryContext, chainsaw, armorModifiers, gameState, diceInterpreter);
					injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
				}
			}
		}
	}

	private void handleChainsawAndMb(InjuryContext injuryContext, Skill chainsaw, Set<ArmorModifier> armorModifiers,
		GameState gameState, DiceInterpreter diceInterpreter) {
		Optional<ArmorModifier> mbOpt = armorModifiers.stream()
			.filter(mod -> mod.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnBlock))
			.findFirst();

		if (chainsaw == null || !mbOpt.isPresent()) {
			injuryContext.addArmorModifiers(armorModifiers);
			return;
		}

		ArmorModifier mb = mbOpt.get();

		armorModifiers.remove(mb);

		injuryContext.clearArmorModifiers();
		injuryContext.addArmorModifiers(armorModifiers);
		injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));

		if (!injuryContext.isArmorBroken()) {
			injuryContext.addArmorModifier(mb);
		}
	}

	public Mode getMode() {
		return mode;
	}

	public enum Mode {
		REGULAR, USE_MODIFIERS_AGAINST_TEAM_MATES, DO_NOT_USE_MODIFIERS, USE_ARMOUR_MODIFIERS_ONLY_AGAINST_TEAM_MATES
	}
}