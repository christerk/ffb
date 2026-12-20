package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.model.skill.SkillUsageType;
import com.fumbbl.ffb.modifiers.ArmorModifier;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * An automatic Mighty Blow is offered on the armour roll instead, if the attacker could use an unused skill limited to
 * once per drive, half or game on that roll. The coach then decides which skill to spend. Otherwise Mighty Blow stays
 * automatic, also on the injury roll.
 */
public class MightyBlowArmourChoiceService {

	private static final Set<SkillUsageType> LIMITED_USAGE =
		EnumSet.of(SkillUsageType.ONCE_PER_DRIVE, SkillUsageType.ONCE_PER_HALF, SkillUsageType.ONCE_PER_GAME);

	private final InjuryNodeEvaluationService evaluationService;
	private final InjuryModificationCandidateService candidateService;
	private final InjuryModificationCombinationService combinationService;

	public MightyBlowArmourChoiceService(InjuryNodeEvaluationService evaluationService,
		InjuryModificationCandidateService candidateService, InjuryModificationCombinationService combinationService) {
		this.evaluationService = evaluationService;
		this.candidateService = candidateService;
		this.combinationService = combinationService;
	}

	/**
	 * Takes an automatically applied Mighty Blow off the armour roll of the evaluated root and offers it there, if an
	 * option of the attacker's armour decision then contains a limited skill.
	 */
	public void decide(InjuryChainContext context, InjuryContext template, InjuryNode root) {
		InjuryTree tree = context.getTree();
		String attackerId = tree.getAttackerRoleId();
		InjuryContext rootContext = root.getContext();
		if (attackerId == null || !attackerId.equals(rootContext.fAttackerId) || rootContext.getArmorRoll() == null) {
			return;
		}
		Player<?> attacker = context.getGame().getPlayerById(attackerId);
		Optional<ArmorModifier> mightyBlow = Arrays.stream(rootContext.getArmorModifiers())
			.filter(modifier -> modifier.isRegisteredToSkillWithProperty(NamedProperties.affectsEitherArmourOrInjuryOnBlock))
			.findFirst();
		if (attacker == null || !mightyBlow.isPresent()) {
			return;
		}
		List<Skill> limitedSkills = limitedArmourSkills(attacker, mightyBlow.get().getRegisteredTo());
		if (limitedSkills.isEmpty()) {
			return;
		}

		root.getRemovedArmourModifiers().add(mightyBlow.get());
		tree.setMightyBlowOfferedOnArmour(true);
		evaluationService.evaluate(context, template, root);
		if (!limitedSkillOffered(context, template, root, attackerId, limitedSkills)) {
			root.getRemovedArmourModifiers().remove(mightyBlow.get());
			tree.setMightyBlowOfferedOnArmour(false);
			evaluationService.evaluate(context, template, root);
		}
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
	 * for an injury type Mighty Blow applies to.
	 */
	private List<Skill> limitedArmourSkills(Player<?> attacker, Skill mightyBlowSkill) {
		if (mightyBlowSkill == null) {
			return Collections.emptyList();
		}
		List<ChainableInjuryModification> mightyBlow = candidateService.modifications(mightyBlowSkill);
		return attacker.getSkillsIncludingTemporaryOnes().stream()
			.filter(skill -> skill != mightyBlowSkill && LIMITED_USAGE.contains(skill.getSkillUsageType())
				&& !attacker.isUsed(skill))
			.filter(skill -> candidateService.modifications(skill).stream()
				.anyMatch(modification -> modification.ownerSide() == OwnerSide.ATTACKER
					&& modification.phases().contains(InjuryPhase.ARMOUR)
					&& mightyBlow.stream().anyMatch(modification::sharesInjuryTypeWith)))
			.collect(Collectors.toList());
	}
}
