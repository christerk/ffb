package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.ISkillProperty;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.model.skill.SkillUsageType;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.server.util.bb2025.FoulAssistService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The automatically applied armour modifiers of Mighty Blow on blocks, and of Dirty Player and A Sneaky Pair on fouls,
 * are offered on the armour roll instead, if the attacker could use an unused skill limited to once per drive, half
 * or game or offensive assists they are asked for on that roll. The coach then decides what to spend, e.g. assists to
 * keep Dirty Player for the injury roll. Otherwise they stay automatic. The skills always
 * stay automatic on the injury roll, their injury modifiers apply whenever their armour modifiers were not used.
 */
public class AutomaticModifierArmourChoiceService {

	private static final Set<SkillUsageType> LIMITED_USAGE =
		EnumSet.of(SkillUsageType.ONCE_PER_DRIVE, SkillUsageType.ONCE_PER_HALF, SkillUsageType.ONCE_PER_GAME);

	private static final List<ISkillProperty> BLOCK_PROPERTIES =
		Collections.singletonList(NamedProperties.affectsEitherArmourOrInjuryOnBlock);

	private static final List<ISkillProperty> FOUL_PROPERTIES = Arrays.asList(
		NamedProperties.affectsEitherArmourOrInjuryOnFoul, NamedProperties.affectsEitherArmourOrInjuryWithPartner);

	private final InjuryNodeEvaluationService evaluationService;
	private final InjuryModificationCandidateService candidateService;
	private final InjuryModificationCombinationService combinationService;
	private final FoulAssistService foulAssistService = new FoulAssistService();

	public AutomaticModifierArmourChoiceService(InjuryNodeEvaluationService evaluationService,
		InjuryModificationCandidateService candidateService, InjuryModificationCombinationService combinationService) {
		this.evaluationService = evaluationService;
		this.candidateService = candidateService;
		this.combinationService = combinationService;
	}

	/**
	 * Takes the automatically applied modifiers off the armour roll of the evaluated node, the root or a re-rolled
	 * armour, and offers their skills there, if an option of the attacker's armour decision then contains a limited skill
	 * or optional assists.
	 */
	public void decide(InjuryChainContext context, InjuryContext template, InjuryNode node) {
		InjuryTree tree = context.getTree();
		String attackerId = tree.getAttackerRoleId();
		InjuryContext nodeContext = node.getContext();
		if (attackerId == null || !attackerId.equals(nodeContext.fAttackerId) || nodeContext.getArmorRoll() == null) {
			return;
		}
		Player<?> attacker = context.getGame().getPlayerById(attackerId);
		List<ArmorModifier> automatic = automaticModifiers(nodeContext);
		if (attacker == null || automatic.isEmpty()) {
			return;
		}
		List<Skill> automaticSkills = automatic.stream().map(ArmorModifier::getRegisteredTo).distinct()
			.collect(Collectors.toList());
		List<Skill> limitedSkills = limitedArmourSkills(attacker, automaticSkills, nodeContext.fInjuryType);
		if (nodeContext.fInjuryType.isFoul() && foulAssistService.isOptional(context.getGameState(), attacker)) {
			limitedSkills.add(foulAssistService.assistSkill(context.getGame()));
		}
		if (limitedSkills.isEmpty()) {
			return;
		}

		node.getRemovedArmourModifiers().addAll(automatic);
		// offers are shared by the whole tree, keep those of other nodes
		List<Skill> newlyOffered = automaticSkills.stream().filter(skill -> !tree.isOfferedOnArmour(skill))
			.collect(Collectors.toList());
		newlyOffered.forEach(tree::offerOnArmour);
		evaluationService.evaluate(context, template, node);
		if (!limitedSkillOffered(context, template, node, attackerId, limitedSkills)) {
			node.getRemovedArmourModifiers().removeAll(automatic);
			newlyOffered.forEach(tree::removeOfferOnArmour);
			evaluationService.evaluate(context, template, node);
		}
	}

	/**
	 * Armour modifiers of the base evaluation belonging to skills that may be offered on the armour roll of the
	 * injury type.
	 */
	private List<ArmorModifier> automaticModifiers(InjuryContext rootContext) {
		InjuryType injuryType = rootContext.fInjuryType;
		List<ISkillProperty> properties = injuryType != null && injuryType.isFoul() ? FOUL_PROPERTIES : BLOCK_PROPERTIES;
		return Arrays.stream(rootContext.getArmorModifiers())
			.filter(modifier -> modifier.getRegisteredTo() != null)
			.filter(modifier -> properties.stream().anyMatch(modifier::isRegisteredToSkillWithProperty))
			.collect(Collectors.toList());
	}

	private boolean limitedSkillOffered(InjuryChainContext context, InjuryContext template, InjuryNode root,
		String attackerId, List<Skill> limitedSkills) {
		DecisionGroup group = new DecisionGroup(InjuryPhase.ARMOUR, OwnerSide.ATTACKER, attackerId);
		List<InjuryModificationCandidate> candidates = candidateService.candidates(context, root, group,
			EligibilityMode.BUILD);
		return combinationService.options(context, template, root, group, candidates).stream()
			.anyMatch(option -> option.getOption().getSkills().stream().anyMatch(limitedSkills::contains));
	}

	/**
	 * Unused skills of the attacker limited to once per drive, half or game that can modify the attacker's armour roll
	 * of the injury type.
	 */
	private List<Skill> limitedArmourSkills(Player<?> attacker, List<Skill> automaticSkills, InjuryType injuryType) {
		return attacker.getSkillsIncludingTemporaryOnes().stream()
			.filter(skill -> !automaticSkills.contains(skill) && LIMITED_USAGE.contains(skill.getSkillUsageType())
				&& !attacker.isUsed(skill))
			.filter(skill -> candidateService.modifications(skill).stream()
				.anyMatch(modification -> modification.ownerSide() == OwnerSide.ATTACKER
					&& modification.phases().contains(InjuryPhase.ARMOUR)
					&& modification.isValidType(injuryType)))
			.collect(Collectors.toCollection(ArrayList::new));
	}
}
