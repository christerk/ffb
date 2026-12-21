package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.ArmorModifierFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.injury.mixed.FoulForSpp;
import com.fumbbl.ffb.injury.mixed.FoulForSppWithChainsaw;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.modifiers.ArmorModifierContext;
import com.fumbbl.ffb.modifiers.InjuryModifier;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.injury.injuryType.ModificationAwareInjuryTypeServer;
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.InjuryPhase;
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.OptionalSkillModifierService;
import com.fumbbl.ffb.util.UtilCards;
import com.fumbbl.ffb.util.UtilPlayer;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.util.Optional;
import java.util.Set;

@RulesCollection(Rules.BB2025)
public class InjuryTypeFoulForSpp extends ModificationAwareInjuryTypeServer<FoulForSpp> {
	private boolean useChainsaw;

	public InjuryTypeFoulForSpp() {
		this(false);
	}

	public InjuryTypeFoulForSpp(boolean useChainsaw) {
		super(useChainsaw ? new FoulForSppWithChainsaw() : new FoulForSpp());
		this.useChainsaw = useChainsaw;
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.USE_CHAINSAW.addTo(jsonObject, useChainsaw);
		return jsonObject;
	}

	@Override
	public InjuryTypeFoulForSpp initFrom(IFactorySource source, JsonValue jsonValue) {
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		if (IServerJsonOption.USE_CHAINSAW.isDefinedIn(jsonObject)) {
			useChainsaw = IServerJsonOption.USE_CHAINSAW.getFrom(source, jsonObject);
			injuryType = useChainsaw ? new FoulForSppWithChainsaw() : new FoulForSpp();
		}
		super.initFrom(source, jsonValue);
		return this;
	}

	@Override
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> attacker,
		Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate, InjuryContext injuryContext) {
		InjuryModifierFactory factory = game.getFactory(FactoryType.Factory.INJURY_MODIFIER);
		injuryContext.setInjuryRoll(diceRoller.rollInjury());

		Set<InjuryModifier> armorModifiers = factory.findInjuryModifiers(game, injuryContext, attacker,
			defender, isStab(), isFoul(), isVomitLike());
		new OptionalSkillModifierService().removeOptional(gameState, attacker, armorModifiers, injuryType(),
			InjuryPhase.INJURY, injuryContext.getArmorRoll());
		injuryContext.addInjuryModifiers(armorModifiers);

		setInjury(defender, gameState, diceRoller, injuryContext);
	}

	@Override
	protected void armourRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> attacker,
		Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate,
		DiceInterpreter diceInterpreter, InjuryContext injuryContext, boolean roll) {
		// Blatant Foul breaks armor without roll
		if (game.isActive(NamedProperties.foulBreaksArmourWithoutRoll)) {
			injuryContext.setArmorBroken(true);
		}

		if (!injuryContext.isArmorBroken()) {

			if (roll) {
				injuryContext.setArmorRoll(diceRoller.rollArmour());
			}

			if (useChainsaw) {
				if (UtilCards.hasUnusedSkillWithProperty(defender, NamedProperties.ignoresArmourModifiersFromSkills)) {
					injuryContext.addArmorModifiers(defender.getSkillWithProperty(NamedProperties.ignoresArmourModifiersFromSkills).getArmorModifiers());
				} else {
					Optional<Skill> attackerHasChainsaw = Optional.ofNullable(attacker.getSkillWithProperty(NamedProperties.blocksLikeChainsaw));
					attackerHasChainsaw.ifPresent(skill -> skill.getArmorModifiers().forEach(injuryContext::addArmorModifier));
				}
			}

			ArmorModifierFactory armorModifierFactory = game.getFactory(FactoryType.Factory.ARMOUR_MODIFIER);
			ArmorModifierContext context = new ArmorModifierContext(game, attacker, defender, false, true, UtilPlayer.findFoulAssists(game, attacker, defender));

			armorModifierFactory.getFoulAssist(context).forEach(injuryContext::addArmorModifier);

			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));

			if (!injuryContext.isArmorBroken()) {
				Set<ArmorModifier> armorModifiers = armorModifierFactory.findArmorModifiers(game, attacker, defender, isStab(),
					isFoul());
				new OptionalSkillModifierService().removeOptional(gameState, attacker, armorModifiers, injuryType(),
					InjuryPhase.ARMOUR, injuryContext.getArmorRoll());

				Optional<ArmorModifier> sneakyPair = armorModifiers.stream()
					.filter(modifier -> modifier.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryWithPartner))
					.findFirst();
				sneakyPair.ifPresent(armorModifiers::remove);

				injuryContext.addArmorModifiers(armorModifiers);
				injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));

				if (!injuryContext.isArmorBroken() && sneakyPair.isPresent()) {
					injuryContext.addArmorModifier(sneakyPair.get());
					injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
				}
			}

		}
	}
}
