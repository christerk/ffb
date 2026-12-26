package com.fumbbl.ffb.server.injury.injuryType.bb2025;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryModifierFactory;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.ISkillProperty;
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

import java.util.Optional;

/**
 * A player falling out of the tackle zone of an Arm Bar player, who is the attacker of the injury and earns SPP.
 */
public abstract class AbstractInjuryTypeArmBar<T extends InjuryType> extends ModificationAwareInjuryTypeServer<T> {

	private final ISkillProperty armBarProperty;
	private String armBarPlayerId;
	private boolean armBarChosen;

	/**
	 * @param armBarProperty the property of Arm Bar for this kind of fall
	 * @param armBarChosen   whether the coach already decided to use Arm Bar by selecting the player, it is then applied
	 *                       without asking again
	 */
	protected AbstractInjuryTypeArmBar(T injuryType, ISkillProperty armBarProperty, Player<?> armBarPlayer,
		boolean armBarChosen) {
		super(injuryType);
		this.armBarProperty = armBarProperty;
		this.armBarPlayerId = armBarPlayer != null ? armBarPlayer.getId() : null;
		this.armBarChosen = armBarChosen;
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.ARM_BAR_PLAYER_ID.addTo(jsonObject, armBarPlayerId);
		IServerJsonOption.ARM_BAR_CHOICE.addTo(jsonObject, armBarChosen);
		return jsonObject;
	}

	@Override
	public AbstractInjuryTypeArmBar<T> initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		armBarPlayerId = IServerJsonOption.ARM_BAR_PLAYER_ID.getFrom(source, jsonObject);
		if (IServerJsonOption.ARM_BAR_CHOICE.isDefinedIn(jsonObject)) {
			armBarChosen = IServerJsonOption.ARM_BAR_CHOICE.getFrom(source, jsonObject);
		}
		return this;
	}

	@Override
	protected void armourRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> attacker,
		Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate,
		DiceInterpreter diceInterpreter, InjuryContext injuryContext, boolean roll) {

		Player<?> armBarPlayer = game.getPlayerById(armBarPlayerId);
		if (armBarPlayer != null) {
			injuryContext.setAttackerId(armBarPlayer.getId());
		}

		if (!injuryContext.isArmorBroken()) {
			if (roll) {
				injuryContext.setArmorRoll(diceRoller.rollArmour());
			}
			if (UtilCards.hasUnusedSkillWithProperty(defender, NamedProperties.ignoresArmourModifiersFromSkills)) {
				injuryContext.addArmorModifiers(defender.getSkillWithProperty(NamedProperties.ignoresArmourModifiersFromSkills).getArmorModifiers());
			} else {
				Optional.ofNullable(defender.getSkillWithProperty(NamedProperties.blocksLikeChainsaw))
					.ifPresent(skill -> skill.getArmorModifiers().forEach(injuryContext::addArmorModifier));
			}
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
		}

		Skill avOrInjModifierSkill = automaticModifierSkill(gameState, armBarPlayer, defender);

		if (!injuryContext.isArmorBroken() && avOrInjModifierSkill != null) {
			avOrInjModifierSkill.getArmorModifiers().forEach(injuryContext::addArmorModifier);
			injuryContext.setArmorBroken(diceInterpreter.isArmourBroken(gameState, injuryContext));
		}
	}

	@Override
	protected void injuryRoll(Game game, GameState gameState, DiceRoller diceRoller, Player<?> attacker,
		Player<?> defender, FieldCoordinate defenderCoordinate, FieldCoordinate fromCoordinate,
		InjuryContext injuryContext) {

		Player<?> armBarPlayer = game.getPlayerById(armBarPlayerId);
		if (armBarPlayer != null) {
			injuryContext.setAttackerId(armBarPlayer.getId());
		}

		Skill avOrInjModifierSkill = automaticModifierSkill(gameState, armBarPlayer, defender);

		if (avOrInjModifierSkill != null
			&& avOrInjModifierSkill.getArmorModifiers().stream().anyMatch(injuryContext::hasArmorModifier)) {
			avOrInjModifierSkill = null;
		}

		injuryContext.setInjuryRoll(diceRoller.rollInjury());
		InjuryModifierFactory factory = game.getFactory(FactoryType.Factory.INJURY_MODIFIER);
		factory.findInjuryModifiers(game, injuryContext, attacker,
			defender, isStab(), isFoul(), isVomitLike()).forEach(injuryModifier -> injuryContext.addInjuryModifier(injuryModifier));
		if (avOrInjModifierSkill != null) {
			avOrInjModifierSkill.getInjuryModifiers().forEach(injuryContext::addInjuryModifier);
		}

		setInjury(defender, gameState, diceRoller, injuryContext);
	}

	@Override
	public Optional<Player<?>> optionalSkillAttacker(GameState gameState, Player<?> defender, FieldCoordinate fromCoordinate) {
		Player<?> armBarPlayer = gameState.getGame().getPlayerById(armBarPlayerId);
		return isOptional(gameState, armBarPlayer, avOrInjModifierSkill(armBarPlayer, defender))
			? Optional.of(armBarPlayer) : Optional.empty();
	}

	/**
	 * The Arm Bar applied automatically, i.e. unless its coach still has to be asked for it.
	 */
	private Skill automaticModifierSkill(GameState gameState, Player<?> armBarPlayer, Player<?> defender) {
		Skill skill = avOrInjModifierSkill(armBarPlayer, defender);
		return isOptional(gameState, armBarPlayer, skill) ? null : skill;
	}

	private boolean isOptional(GameState gameState, Player<?> armBarPlayer, Skill skill) {
		return !armBarChosen && new OptionalSkillModifierService().isOptional(gameState, armBarPlayer, skill);
	}

	private Skill avOrInjModifierSkill(Player<?> armBarPlayer, Player<?> defender) {
		if (armBarPlayer != null && !UtilCards.hasUnusedSkillWithProperty(defender, NamedProperties.ignoresArmourModifiersFromSkills)) {
			return armBarPlayer.getSkillWithProperty(armBarProperty);
		}

		return null;
	}
}
