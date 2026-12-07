package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.bb2025.DropDodgeForSpp;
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
import com.fumbbl.ffb.server.injury.modification.bb2025.chain.OptionalSkillModifierService;
import com.fumbbl.ffb.util.UtilCards;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.util.Collections;
import java.util.List;
import java.util.Optional;


@RulesCollection(Rules.BB2025)
public class InjuryTypeDropDodgeForSpp extends ModificationAwareInjuryTypeServer<DropDodgeForSpp> {

	private String armBarPlayerId;

	/**
	 * Only used when restoring from json, the Arm Bar player is restored by {@link #initFrom(IFactorySource, JsonValue)}.
	 */
	public InjuryTypeDropDodgeForSpp() {
		this(null);
	}

	public InjuryTypeDropDodgeForSpp(Player<?> armBarPlayer) {
		super(new DropDodgeForSpp());
		this.armBarPlayerId = armBarPlayer != null ? armBarPlayer.getId() : null;
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.ARM_BAR_PLAYER_ID.addTo(jsonObject, armBarPlayerId);
		return jsonObject;
	}

	@Override
	public InjuryTypeDropDodgeForSpp initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		armBarPlayerId = IServerJsonOption.ARM_BAR_PLAYER_ID.getFrom(source, UtilJson.toJsonObject(jsonValue));
		return this;
	}

	@Override
	protected void armourRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate,
		DiceInterpreter diceInterpreter, InjuryContext injuryContext, boolean roll) {

		Player<?> armBarPlayer = game.getPlayerById(armBarPlayerId);
		OptionalSkillModifierService optionalService = new OptionalSkillModifierService();
		if (armBarPlayer != null && !optionalService.isOptional(gameState, armBarPlayer, armBar(armBarPlayer))) {
			injuryContext.setAttackerId(armBarPlayer.getId());
		}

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

		Skill avOrInjModifierSkill = optionalService.unlessOptional(gameState, armBarPlayer, avOrInjModifierSkill(armBarPlayer, pDefender)).orElse(null);

		if (!injuryContext.isArmorBroken() && avOrInjModifierSkill != null) {
			avOrInjModifierSkill.getArmorModifiers().forEach(injuryContext::addArmorModifier);
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
		}
	}

	@Override
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> pAttacker,
		Player<?> pDefender, FieldCoordinate pDefenderCoordinate, FieldCoordinate fromCoordinate,
		InjuryContext injuryContext) {

		Player<?> armBarPlayer = game.getPlayerById(armBarPlayerId);
		OptionalSkillModifierService optionalService = new OptionalSkillModifierService();
		if (armBarPlayer != null && !optionalService.isOptional(gameState, armBarPlayer, armBar(armBarPlayer))) {
			injuryContext.setAttackerId(armBarPlayer.getId());
		}

		Skill avOrInjModifierSkill = optionalService.unlessOptional(gameState, armBarPlayer, avOrInjModifierSkill(armBarPlayer, pDefender)).orElse(null);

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

	@Override
	public List<Player<?>> optionalSkillAttackers(GameState gameState, Player<?> defender, FieldCoordinate fromCoordinate) {
		Player<?> armBarPlayer = gameState.getGame().getPlayerById(armBarPlayerId);
		if (avOrInjModifierSkill(armBarPlayer, defender) != null
			&& new OptionalSkillModifierService().isOptional(gameState, armBarPlayer, armBar(armBarPlayer))) {
			return Collections.singletonList(armBarPlayer);
		}
		return Collections.emptyList();
	}

	@Override
	public boolean optionalSkillOwnerBecomesAttacker() {
		return true;
	}

	private Skill armBar(Player<?> armBarPlayer) {
		return armBarPlayer.getSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnDodge);
	}

	private Skill avOrInjModifierSkill(Player<?> armBarPlayer, Player<?> pDefender) {
		if (armBarPlayer != null && !UtilCards.hasUnusedSkillWithProperty(pDefender, NamedProperties.ignoresArmourModifiersFromSkills)) {
			return armBarPlayer.getSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnDodge);
		}

		return null;
	}
}
