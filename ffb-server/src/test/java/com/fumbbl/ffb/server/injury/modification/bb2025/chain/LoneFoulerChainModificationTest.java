package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.factory.INamedObjectFactory;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.mechanics.SkillMechanic;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.PrayerState;
import com.fumbbl.ffb.server.step.bb2025.shared.StallingExtension;
import com.fumbbl.ffb.util.UtilPlayer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class LoneFoulerChainModificationTest {

	private static final String ATTACKER_ID = "attacker";
	private static final String DEFENDER_ID = "defender";

	private GameState gameState;
	private Game game;
	private Player<?> attacker;
	private Team attackerTeam;
	private PrayerState prayerState;
	private StallingExtension stallingExtension;
	private MockedStatic<UtilPlayer> utilPlayer;
	private LoneFoulerChainModification modification;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		game = mock(Game.class);
		attacker = mock(Player.class);
		Player<?> defender = mock(Player.class);
		stallingExtension = mock(StallingExtension.class);

		when(game.getPlayerById(ATTACKER_ID)).thenAnswer(invocation -> attacker);
		when(game.getPlayerById(DEFENDER_ID)).thenAnswer(invocation -> defender);
		attackerTeam = mock(Team.class);
		when(attackerTeam.getId()).thenReturn("attackerTeam");
		when(attacker.getTeam()).thenReturn(attackerTeam);
		prayerState = new PrayerState();
		when(gameState.getPrayerState()).thenReturn(prayerState);
		when(defender.getTeam()).thenReturn(mock(Team.class));
		when(gameState.getGame()).thenReturn(game);

		INamedObjectFactory<?> mechanicFactory = mock(INamedObjectFactory.class);
		doReturn(mock(SkillMechanic.class)).when(mechanicFactory).forName(Mechanic.Type.SKILL.name());
		doReturn(mechanicFactory).when(game).getFactory(FactoryType.Factory.MECHANIC);

		utilPlayer = mockStatic(UtilPlayer.class);
		givenAssists(0, 0);

		modification = new LoneFoulerChainModification(stallingExtension);
	}

	@AfterEach
	void tearDown() {
		utilPlayer.close();
	}

	private void givenAssists(int offensive, int defensive) {
		utilPlayer.when(() -> UtilPlayer.findOffensiveFoulAssists(any(), any(), any(), any())).thenReturn(offensive);
		utilPlayer.when(() -> UtilPlayer.findDefensiveFoulAssists(any(), any(), any())).thenReturn(defensive);
	}

	private boolean applicable(boolean armourBroken, int... armourRoll) {
		InjuryContext context = new InjuryContext();
		context.setAttackerId(ATTACKER_ID);
		context.setDefenderId(DEFENDER_ID);
		context.setInjuryType(new Foul());
		context.setArmorBroken(armourBroken);
		context.setArmorRoll(armourRoll);
		InjuryNode node = new InjuryNode();
		node.setContext(context);
		return modification.isApplicable(new InjuryChainContext(gameState, new InjuryTree()), node, InjuryPhase.ARMOUR,
			ATTACKER_ID, EligibilityMode.OFFER);
	}

	@Test
	void offeredWhenArmourHolds() {
		assertTrue(applicable(false, 2, 3));
	}

	@Test
	void offeredWhenArmourBreaksWithDouble() {
		assertTrue(applicable(true, 5, 5));
	}

	@Test
	void notOfferedWhenArmourBreaksWithoutDouble() {
		assertFalse(applicable(true, 5, 6));
	}

	@Test
	void offeredWhenArmourBreaksWithoutDoubleUnderScrutiny() {
		prayerState.addUnderScrutiny(attackerTeam);

		assertTrue(applicable(true, 5, 6));
	}

	@Test
	void offeredWhenArmourBreaksWithoutDoubleButTeamMateWouldBeStalling() {
		when(stallingExtension.wouldEndOfTurnTriggerStallingRoll(game, attacker)).thenReturn(true);

		assertTrue(applicable(true, 5, 6));
	}

	@Test
	void notOfferedWithOffensiveAssist() {
		givenAssists(1, 0);

		assertFalse(applicable(false, 2, 3));
	}

	@Test
	void notOfferedWithDefensiveAssistEvenWhenArmourBreaksWithDouble() {
		givenAssists(0, 1);

		assertFalse(applicable(true, 5, 5));
	}

	@Test
	void notOfferedWithAssistsEvenWhenTeamMateWouldBeStalling() {
		givenAssists(1, 1);
		when(stallingExtension.wouldEndOfTurnTriggerStallingRoll(game, attacker)).thenReturn(true);

		assertFalse(applicable(false, 2, 3));
	}
}
