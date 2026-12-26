package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.report.mixed.ReportOldPro;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.GameState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Team-mates hurt by Squig Rage are treated like the victims of Animal Savagery.
 */
class TeamMateLashOutChainModificationTest {

	private static final String ATTACKER_ID = "attacker";
	private static final String DEFENDER_ID = "defender";

	private GameState gameState;
	private Team team;
	private Player<?> defender;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		Game game = mock(Game.class);
		team = mock(Team.class);
		Player<?> attacker = mock(Player.class);
		defender = mock(Player.class);
		FieldModel fieldModel = mock(FieldModel.class);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		DiceRoller diceRoller = mock(DiceRoller.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getDiceRoller()).thenReturn(diceRoller);
		when(diceRoller.rollDice(6)).thenReturn(5);
		when(game.getPlayerById(ATTACKER_ID)).thenAnswer(invocation -> attacker);
		when(game.getPlayerById(DEFENDER_ID)).thenAnswer(invocation -> defender);
		when(attacker.getTeam()).thenReturn(team);
		when(defender.getTeam()).thenReturn(team);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		doReturn(attacker).when(actingPlayer).getPlayer();
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(fieldModel.getPlayerState(attacker)).thenReturn(new PlayerState(PlayerState.STANDING).changeActive(true));
	}

	@Test
	void oldProDoesNotTreatLashOutAtTeamMateAsSelfInflicted() {
		assertFalse(oldProSelfInflicted(ApothecaryMode.ANIMAL_SAVAGERY));
		assertFalse(oldProSelfInflicted(ApothecaryMode.SQUIG_RAGE));
	}

	@Test
	void oldProTreatsOtherTeamMateInjuriesAsSelfInflicted() {
		assertTrue(oldProSelfInflicted(ApothecaryMode.DEFENDER));
		assertTrue(oldProSelfInflicted(ApothecaryMode.ATTACKER));
	}

	@Test
	void savageMaulingTreatsLashOutCasualtyLikeOpponentCasualty() {
		assertFalse(savageMaulingApplicable(ApothecaryMode.ANIMAL_SAVAGERY));
		assertFalse(savageMaulingApplicable(ApothecaryMode.SQUIG_RAGE));
	}

	@Test
	void savageMaulingIsApplicableForOtherTeamMateCasualties() {
		assertTrue(savageMaulingApplicable(ApothecaryMode.DEFENDER));
		assertTrue(savageMaulingApplicable(ApothecaryMode.ATTACKER));
	}

	@Test
	void opponentCasualtyIsNotReRolled() {
		when(defender.getTeam()).thenReturn(mock(Team.class));

		assertFalse(savageMaulingApplicable(ApothecaryMode.DEFENDER));
	}

	@Test
	void opponentBadlyHurtWithoutCasualtyRollIsReRolled() {
		when(defender.getTeam()).thenReturn(mock(Team.class));

		assertTrue(savageMaulingApplicable(ApothecaryMode.DEFENDER, null));
	}

	private boolean oldProSelfInflicted(ApothecaryMode mode) {
		InjuryTree tree = new InjuryTree();
		InjuryContext parentContext = context(mode);
		parentContext.setArmorRoll(new int[]{3, 4});
		InjuryNode parent = new InjuryNode();
		parent.setContext(parentContext);
		tree.addNode(parent);
		InjuryNode child = new InjuryNode();
		child.setParentId(parent.getId());

		new OldProChainModification().apply(new InjuryChainContext(gameState, tree), child, InjuryPhase.ARMOUR, ATTACKER_ID);

		return ((ReportOldPro) child.getEdgeReports().getReports()[0]).isSelfInflicted();
	}

	private boolean savageMaulingApplicable(ApothecaryMode mode) {
		return savageMaulingApplicable(mode, new int[]{4});
	}

	private boolean savageMaulingApplicable(ApothecaryMode mode, int[] casualtyRoll) {
		InjuryContext context = context(mode);
		context.setCasualtyRoll(casualtyRoll);
		context.setArmorBroken(true);
		context.setInjuryRoll(new int[]{4, 5});
		InjuryNode node = new InjuryNode();
		node.setContext(context);

		return new SavageMaulingChainModification().isApplicable(new InjuryChainContext(gameState, new InjuryTree()),
			node, InjuryPhase.INJURY, ATTACKER_ID, EligibilityMode.OFFER);
	}

	private InjuryContext context(ApothecaryMode mode) {
		InjuryContext context = new InjuryContext();
		context.setAttackerId(ATTACKER_ID);
		context.setDefenderId(DEFENDER_ID);
		context.setApothecaryMode(mode);
		context.setInjuryType(new Block());
		context.setInjury(new PlayerState(PlayerState.BADLY_HURT));
		context.setCasualtyRoll(new int[]{4});
		return context;
	}
}
