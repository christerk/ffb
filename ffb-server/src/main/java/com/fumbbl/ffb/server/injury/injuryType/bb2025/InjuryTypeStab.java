package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.ArmorModifierFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.common.Stab;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.modifiers.InjuryModifier;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.injury.injuryType.ModificationAwareInjuryTypeServer;
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.OptionalSkillModifierService;
import com.fumbbl.ffb.util.UtilCards;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.util.Optional;
import java.util.Set;

@RulesCollection(Rules.BB2025)
public class InjuryTypeStab extends ModificationAwareInjuryTypeServer<Stab> {
	private boolean useInjuryModifiers;
	private boolean addDefenderChainsaw;

	public InjuryTypeStab() {
		this(true);
	}

	public InjuryTypeStab(boolean useInjuryModifiers) {
		this(useInjuryModifiers, false);
	}

	public InjuryTypeStab(boolean useInjuryModifiers, boolean addDefenderChainsaw) {
		super(new Stab());
		this.useInjuryModifiers = useInjuryModifiers;
		this.addDefenderChainsaw = addDefenderChainsaw;
		super.setFailedArmourPlacesProne(false);
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.USE_INJURY_MODIFIERS.addTo(jsonObject, useInjuryModifiers);
		IServerJsonOption.ADD_DEFENDER_CHAINSAW.addTo(jsonObject, addDefenderChainsaw);
		return jsonObject;
	}

	@Override
	public InjuryTypeStab initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		if (IServerJsonOption.USE_INJURY_MODIFIERS.isDefinedIn(jsonObject)) {
			useInjuryModifiers = IServerJsonOption.USE_INJURY_MODIFIERS.getFrom(source, jsonObject);
		}
		if (IServerJsonOption.ADD_DEFENDER_CHAINSAW.isDefinedIn(jsonObject)) {
			addDefenderChainsaw = IServerJsonOption.ADD_DEFENDER_CHAINSAW.getFrom(source, jsonObject);
		}
		return this;
	}

	public boolean isUseInjuryModifiers() {
		return useInjuryModifiers;
	}

	@Override
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> attacker,
		Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate, InjuryContext injuryContext) {
		injuryContext.setInjuryRoll(diceRoller.rollInjury());

		if (useInjuryModifiers) {
			InjuryModifierFactory factory = game.getFactory(FactoryType.Factory.INJURY_MODIFIER);
			Set<InjuryModifier> injuryModifiers = factory.findInjuryModifiers(game, injuryContext, attacker,
				defender, isStab(), isFoul(), isVomitLike());
			new OptionalSkillModifierService().removeOptional(gameState, attacker, injuryModifiers, injuryType());
			injuryContext.addInjuryModifiers(injuryModifiers);
		}
		setInjury(defender, gameState, diceRoller, injuryContext);
	}

	@Override
	protected void armourRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> attacker,
		Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate,
		DiceInterpreter diceInterpreter, InjuryContext injuryContext, boolean roll) {
		if (!injuryContext.isArmorBroken()) {

			ArmorModifierFactory armorModifierFactory = game.getFactory(FactoryType.Factory.ARMOUR_MODIFIER);
			Set<ArmorModifier> modifiers = armorModifierFactory.findArmorModifiers(game, attacker, defender, isStab(), isFoul());
			new OptionalSkillModifierService().removeOptional(gameState, attacker, modifiers, injuryType());

			Optional<ArmorModifier> sneakyPair = modifiers.stream()
				.filter(modifier -> modifier.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryWithPartner))
				.findFirst();
			sneakyPair.ifPresent(modifiers::remove);

			injuryContext.addArmorModifiers(modifiers);

			if (UtilCards.hasUnusedSkillWithProperty(defender, NamedProperties.ignoresArmourModifiersFromSkills)) {
				injuryContext.addArmorModifiers(defender.getSkillWithProperty(NamedProperties.ignoresArmourModifiersFromSkills).getArmorModifiers());
			} else {
				Skill chainsaw = addDefenderChainsaw ? defender.getSkillWithProperty(NamedProperties.blocksLikeChainsaw) : null;
				if (chainsaw != null) {
					injuryContext.addArmorModifiers(chainsaw.getArmorModifiers());
				}
			}

			if (roll) {
				injuryContext.setArmorRoll(diceRoller.rollArmour());
			}
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));

			if (!injuryContext.isArmorBroken() && sneakyPair.isPresent()) {
				injuryContext.addArmorModifier(sneakyPair.get());
				injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
			}
		}
	}

	@Override
	protected void savedByArmour(InjuryContext injuryContext) {
		injuryContext.setInjury(null);
	}
}