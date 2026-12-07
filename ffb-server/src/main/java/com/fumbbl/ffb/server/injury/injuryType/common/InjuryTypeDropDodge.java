package com.fumbbl.ffb.server.injury.injuryType.common;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.common.DropDodge;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.injury.injuryType.ModificationAwareInjuryTypeServer;
import com.fumbbl.ffb.util.UtilCards;
import com.fumbbl.ffb.util.UtilPlayer;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RulesCollection(Rules.COMMON)
public class InjuryTypeDropDodge extends ModificationAwareInjuryTypeServer<DropDodge> {
	private String divingTacklerId;
	private boolean useArmBarModifiers;

	public InjuryTypeDropDodge() {
		this(null, true);
	}

	public InjuryTypeDropDodge(Player<?> divingTackler) {
		this(divingTackler, true);
	}

	public InjuryTypeDropDodge(boolean useArmBarModifiers) {
		this(null, useArmBarModifiers);
	}

	private InjuryTypeDropDodge(Player<?> divingTackler, boolean useArmBarModifiers) {
		super(new DropDodge());
		this.divingTacklerId = divingTackler != null ? divingTackler.getId() : null;
		this.useArmBarModifiers = useArmBarModifiers;
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.DIVING_TACKLER_ID.addTo(jsonObject, divingTacklerId);
		IServerJsonOption.USE_ARM_BAR_MODIFIERS.addTo(jsonObject, useArmBarModifiers);
		return jsonObject;
	}

	@Override
	public InjuryTypeDropDodge initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		divingTacklerId = IServerJsonOption.DIVING_TACKLER_ID.getFrom(source, jsonObject);
		if (IServerJsonOption.USE_ARM_BAR_MODIFIERS.isDefinedIn(jsonObject)) {
			useArmBarModifiers = IServerJsonOption.USE_ARM_BAR_MODIFIERS.getFrom(source, jsonObject);
		}
		return this;
	}

	@Override
	protected void armourRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate,
		DiceInterpreter diceInterpreter, InjuryContext injuryContext, boolean roll) {

		if (!injuryContext.isArmorBroken()) {
			if (roll) {
				injuryContext.setArmorRoll(diceRoller.rollArmour());
			}
			if (UtilCards.hasUnusedSkillWithProperty(pDefender, NamedProperties.ignoresArmourModifiersFromSkills)) {
				injuryContext.addArmorModifiers(pDefender.getSkillWithProperty(NamedProperties.ignoresArmourModifiersFromSkills).getArmorModifiers());
			} else {
				Optional.ofNullable(pDefender.getSkillWithProperty(NamedProperties.blocksLikeChainsaw))
					.ifPresent(skill -> skill.getArmorModifiers().forEach(injuryContext::addArmorModifier));
			}
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
		}

		Skill avOrInjModifierSkill = null;

		if (useArmBarModifiers && fromCoordinate != null) {
			avOrInjModifierSkill = avOrInjModifierSkill(game, pDefender, fromCoordinate);
		}

		if (!injuryContext.isArmorBroken() && avOrInjModifierSkill != null) {
			avOrInjModifierSkill.getArmorModifiers().forEach(injuryContext::addArmorModifier);
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
		}
	}

	@Override
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate,
		InjuryContext injuryContext) {

		Skill avOrInjModifierSkill = null;

		if (useArmBarModifiers && fromCoordinate != null) {
			avOrInjModifierSkill = avOrInjModifierSkill(game, pDefender, fromCoordinate);
		}

		if (avOrInjModifierSkill != null
			&& avOrInjModifierSkill.getArmorModifiers().stream().anyMatch(injuryContext::hasArmorModifier)) {
			avOrInjModifierSkill = null;
		}

		injuryContext.setInjuryRoll(diceRoller.rollInjury());
		InjuryModifierFactory factory = game.getFactory(FactoryType.Factory.INJURY_MODIFIER);
		factory.findInjuryModifiers(game, injuryContext, pAttacker,
			pDefender, isStab(), isFoul(), isVomitLike()).forEach(injuryModifier -> injuryContext.addInjuryModifier(injuryModifier));
		if (avOrInjModifierSkill != null) {
			avOrInjModifierSkill.getInjuryModifiers().forEach(injuryContext::addInjuryModifier);
		}

		setInjury(pDefender, gameState, diceRoller, injuryContext);
	}

	private Skill avOrInjModifierSkill(Game game, Player<?> pDefender, FieldCoordinate fromCoordinate) {
		Set<Player<?>> players = Arrays.stream(UtilPlayer.findAdjacentPlayersWithTacklezones(game, game.getOtherTeam(pDefender.getTeam()), fromCoordinate, false))
			.collect(Collectors.toSet());

		Player<?> shadowingOrDtPlayer = game.getFieldModel().getPlayer(fromCoordinate);

		if (shadowingOrDtPlayer != null) {
			players.add(shadowingOrDtPlayer);
		}

		if (!UtilCards.hasUnusedSkillWithProperty(pDefender, NamedProperties.ignoresArmourModifiersFromSkills)) {
			return players.stream().filter(player -> game.getFieldModel().getPlayerState(player).hasTacklezones())
				.map(player -> player.getSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnDodge))
				.filter(Objects::nonNull).findFirst().orElseGet(() -> {

					Player<?> divingTackler = game.getPlayerById(divingTacklerId);
					if (divingTackler != null && game.getFieldModel().getPlayerCoordinate(divingTackler).equals(fromCoordinate)) {
						return divingTackler.getSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnDodge);
					}

					return null;
				});
		}

		return null;
	}

}
