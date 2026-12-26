package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.ArmorModifierFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.bb2025.StabForSpp;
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
public class InjuryTypeStabForSpp extends ModificationAwareInjuryTypeServer<StabForSpp> {
	private boolean useInjuryModifiers;
	private boolean addDefenderChainsaw;

	public InjuryTypeStabForSpp() {
		this(true);
	}

	public InjuryTypeStabForSpp(boolean useInjuryModifiers) {
		this(useInjuryModifiers, false);
	}

	public InjuryTypeStabForSpp(boolean useInjuryModifiers, boolean addDefenderChainsaw) {
		super(new StabForSpp());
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
	public InjuryTypeStabForSpp initFrom(IFactorySource source, JsonValue jsonValue) {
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
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate, InjuryContext injuryContext) {
		injuryContext.setInjuryRoll(diceRoller.rollInjury());

		if (useInjuryModifiers) {
			InjuryModifierFactory factory = game.getFactory(FactoryType.Factory.INJURY_MODIFIER);
			Set<InjuryModifier> injuryModifiers = factory.findInjuryModifiers(game, injuryContext, pAttacker,
				pDefender, isStab(), isFoul(), isVomitLike());
			new OptionalSkillModifierService().removeOptional(gameState, pAttacker, injuryModifiers, injuryType());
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
			Set<ArmorModifier> modifiers = armorModifierFactory.findArmorModifiers(game, pAttacker, pDefender, isStab(), isFoul());
			new OptionalSkillModifierService().removeOptional(gameState, pAttacker, modifiers, injuryType());
			
			Optional<ArmorModifier> sneakyPair = modifiers.stream()
				.filter(modifier -> modifier.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryWithPartner))
				.findFirst();
			sneakyPair.ifPresent(modifiers::remove);

			injuryContext.addArmorModifiers(modifiers);

			if (UtilCards.hasUnusedSkillWithProperty(pDefender, NamedProperties.ignoresArmourModifiersFromSkills)) {
				injuryContext.addArmorModifiers(pDefender.getSkillWithProperty(NamedProperties.ignoresArmourModifiersFromSkills).getArmorModifiers());
			} else {
				Skill chainsaw = addDefenderChainsaw ? pDefender.getSkillWithProperty(NamedProperties.blocksLikeChainsaw) : null;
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