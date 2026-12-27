package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.common.BlockProne;
import com.fumbbl.ffb.injury.common.BlockStunned;
import com.fumbbl.ffb.injury.common.Chainsaw;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.common.FoulWithChainsaw;
import com.fumbbl.ffb.injury.common.Stab;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.injury.mixed.FoulForSpp;
import com.fumbbl.ffb.injury.mixed.FoulForSppWithChainsaw;
import com.fumbbl.ffb.injury.mixed.ProjectileVomit;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.report.mixed.ReportOldPro;
import com.fumbbl.ffb.server.util.UtilServerReRoll;
import com.fumbbl.ffb.server.util.bb2025.FoulAssistService;
import com.fumbbl.ffb.util.StringTool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Re-rolls a single armour die, requires a successful Pro roll. When the injury is self inflicted the highest die is
 * re-rolled to save the armour, otherwise the lowest one to break it. A spotted foul can always be re-rolled.
 */
public class OldProChainModification extends ChainableInjuryModification {

	private final SpottedFoulService spottedFoulService = new SpottedFoulService();
	private final FoulAssistService foulAssistService = new FoulAssistService();
	private final OptionalSkillModifierService optionalSkillModifierService = new OptionalSkillModifierService();
	private final InjuryNodeEvaluationService evaluationService = new InjuryNodeEvaluationService();
	private final InjuryModificationCandidateService candidateService = new InjuryModificationCandidateService();

	public OldProChainModification() {
		super(validTypes());
	}

	private static Set<Class<? extends InjuryType>> validTypes() {
		Set<Class<? extends InjuryType>> types = new HashSet<>();
		types.add(Block.class);
		types.add(Chainsaw.class);
		types.add(Foul.class);
		types.add(FoulForSpp.class);
		types.add(FoulForSppWithChainsaw.class);
		types.add(FoulWithChainsaw.class);
		types.add(BlockProne.class);
		types.add(BlockStunned.class);
		types.add(Stab.class);
		types.add(ProjectileVomit.class);
		return types;
	}

	@Override
	public Set<InjuryPhase> phases() {
		return EnumSet.of(InjuryPhase.ARMOUR);
	}

	@Override
	public ModificationEffect effect() {
		return ModificationEffect.RE_ROLL;
	}

	@Override
	public boolean requiresConditionalReRollSkill() {
		return true;
	}

	@Override
	public boolean offeredOnBrokenArmour() {
		return true;
	}

	@Override
	public boolean isApplicable(InjuryChainContext context, InjuryNode node, InjuryPhase phase, String ownerId,
		EligibilityMode mode) {
		Game game = context.getGame();
		InjuryContext injuryContext = node.getContext();
		Player<?> owner = game.getPlayerById(ownerId);
		if (owner == null || !isArmourRolled(node) || !proAvailable(game, owner, mode)) {
			return false;
		}
		boolean selfInflicted = isSelfInflicted(game, injuryContext);
		boolean spotted = spottedFoulService.foulSpottedByArmour(context.getGameState(), injuryContext);
		if (injuryContext.isArmorBroken() != selfInflicted && !spotted) {
			return false;
		}
		return spotted || canChangeResult(context, node, selfInflicted, mode);
	}

	private boolean proAvailable(Game game, Player<?> owner, EligibilityMode mode) {
		if (mode == EligibilityMode.OFFER) {
			return UtilServerReRoll.isProReRollAvailable(owner, game, null);
		}
		return owner.hasSkillProperty(NamedProperties.canRerollOncePerTurn)
			&& game.getActingPlayer().getPlayer() == owner
			&& game.getTurnMode() != TurnMode.DUMP_OFF_PASS_BLOCK
			&& !game.getFieldModel().getPlayerState(owner).hasUsedPro();
	}

	/**
	 * The skills and offensive assists the coach is asked for are part of the best case, as they can still be added after
	 * the re-roll.
	 */
	private boolean canChangeResult(InjuryChainContext context, InjuryNode node, boolean selfInflicted,
		EligibilityMode mode) {
		InjuryContext injuryContext = node.getContext();
		int[] armourRoll = injuryContext.getArmorRoll();
		int replaceIndex = replaceIndex(armourRoll, selfInflicted);
		int[] bestCase = armourRoll.clone();
		bestCase[replaceIndex] = selfInflicted ? 1 : 6;
		int[] originalRoll = injuryContext.fArmorRoll;
		boolean originalBroken = injuryContext.isArmorBroken();
		List<ArmorModifier> originalModifiers = Arrays.asList(injuryContext.getArmorModifiers());
		List<ArmorModifier> optionalModifiers = optionalSkillModifiers(context, node, mode);
		try {
			injuryContext.fArmorRoll = bestCase;
			addOptionalAssists(context, injuryContext);
			injuryContext.fArmorModifiers.addAll(optionalModifiers);
			return evaluationService.isArmourBroken(context.getGameState(), injuryContext) != originalBroken;
		} finally {
			injuryContext.fArmorRoll = originalRoll;
			injuryContext.fArmorModifiers.clear();
			injuryContext.fArmorModifiers.addAll(originalModifiers);
			injuryContext.setArmorBroken(originalBroken);
		}
	}

	/**
	 * Armour modifiers of the attacker's skills set to be asked for (e.g. Dirty Player, Mighty Blow) that apply to
	 * the injury.
	 */
	private List<ArmorModifier> optionalSkillModifiers(InjuryChainContext context, InjuryNode node,
		EligibilityMode mode) {
		InjuryContext injuryContext = node.getContext();
		InjuryType injuryType = injuryContext.fInjuryType;
		Player<?> attacker = context.getGame().getPlayerById(injuryContext.fAttackerId);
		List<ArmorModifier> modifiers = new ArrayList<>();
		if (attacker == null) {
			return modifiers;
		}
		attacker.getSkillsIncludingTemporaryOnes().stream()
			.flatMap(skill -> candidateService.modifications(skill).stream())
			.filter(modification -> modification instanceof OptionalSkillChainModification
				&& modification.isValidType(injuryType)
				&& optionalSkillModifierService.isOptional(context.getGameState(), attacker, modification.getSkill(),
				injuryType, InjuryPhase.ARMOUR)
				&& modification.isApplicable(context, node, InjuryPhase.ARMOUR, attacker.getId(), mode))
			.map(modification -> (OptionalSkillChainModification) modification)
			.forEach(modification -> modifiers.addAll(
				modification.armourModifiers(context, node, attacker, context.getDefender(node))));
		return modifiers;
	}

	private void addOptionalAssists(InjuryChainContext context, InjuryContext injuryContext) {
		Game game = context.getGame();
		Player<?> attacker = game.getPlayerById(injuryContext.fAttackerId);
		Player<?> defender = game.getPlayerById(injuryContext.fDefenderId);
		if (injuryContext.fInjuryType.isFoul() && foulAssistService.isOptional(context.getGameState(), attacker)) {
			injuryContext.fArmorModifiers.removeIf(ArmorModifier::isFoulAssistModifier);
			injuryContext.fArmorModifiers.addAll(foulAssistService.allAssistModifiers(game, attacker, defender));
		}
	}

	@Override
	public void apply(InjuryChainContext context, InjuryNode child, InjuryPhase phase, String ownerId) {
		Game game = context.getGame();
		InjuryContext parent = parentContext(context, child);
		boolean selfInflicted = isSelfInflicted(game, parent);
		int[] armourRoll = parent.getArmorRoll().clone();
		int replaceIndex = replaceIndex(armourRoll, selfInflicted);
		int oldValue = armourRoll[replaceIndex];
		int newValue = context.getTree().getPool().singleArmourReRoll(context.getGameState().getDiceRoller());
		armourRoll[replaceIndex] = newValue;
		child.setArmourDice(armourRoll);
		child.setArmourReRolled(true);
		String playerId = selfInflicted ? parent.fDefenderId : parent.fAttackerId;
		child.addEdgeReport(new ReportOldPro(playerId, oldValue, newValue, selfInflicted));
	}

	private int replaceIndex(int[] armourRoll, boolean selfInflicted) {
		return (armourRoll[0] < armourRoll[1]) != selfInflicted ? 0 : 1;
	}


	private boolean isSelfInflicted(Game game, InjuryContext injuryContext) {
		Player<?> attacker = game.getPlayerById(injuryContext.fAttackerId);
		Player<?> defender = game.getPlayerById(injuryContext.fDefenderId);
		boolean hurtTeamMate = attacker != null && defender != null && attacker.getTeam() == defender.getTeam();
		InjuryType injuryType = injuryContext.fInjuryType;
		return (!StringTool.isProvided(injuryContext.fAttackerId) && (injuryType.isVomitLike() || injuryType.isChainsaw()))
			|| (hurtTeamMate && !isLashOut(injuryContext));
	}

	// team-mates hurt by Animal Savagery or Squig Rage are not considered self-inflicted
	private boolean isLashOut(InjuryContext injuryContext) {
		return injuryContext.getApothecaryMode() == ApothecaryMode.ANIMAL_SAVAGERY
			|| injuryContext.getApothecaryMode() == ApothecaryMode.SQUIG_RAGE;
	}

	@Override
	public SkillUse skillUse(InjuryPhase phase) {
		return SkillUse.RE_ROLL_SINGLE_ARMOUR_DIE;
	}
}
