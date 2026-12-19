package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.PrayerState;
import com.fumbbl.ffb.skill.bb2025.SneakyGit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class OldProChainModificationTest {

	private static final String ATTACKER_ID = "attacker";
	private static final String DEFENDER_ID = "defender";

	private GameState gameState;
	private PrayerState prayerState;
	private Team attackerTeam;
	private Skill sneakyGit;
	private Set<Skill> attackerSkills;
	private DiceInterpreter diceInterpreter;
	private MockedStatic<DiceInterpreter> diceInterpreterStatic;
	private OldProChainModification modification;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		Game game = mock(Game.class);
		Player<?> attacker = mock(Player.class);
		Player<?> defender = mock(Player.class);
		when(gameState.getGame()).thenReturn(game);
		when(game.getPlayerById(ATTACKER_ID)).thenAnswer(invocation -> attacker);
		when(game.getPlayerById(DEFENDER_ID)).thenAnswer(invocation -> defender);
		attackerTeam = mock(Team.class);
		when(attackerTeam.getId()).thenReturn("attackerTeam");
		when(attacker.getTeam()).thenReturn(attackerTeam);
		prayerState = new PrayerState();
		when(gameState.getPrayerState()).thenReturn(prayerState);
		when(defender.getTeam()).thenReturn(mock(Team.class));

		when(attacker.hasSkillProperty(NamedProperties.canRerollOncePerTurn)).thenReturn(true);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		when(actingPlayer.getPlayer()).thenAnswer(invocation -> attacker);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
		FieldModel fieldModel = mock(FieldModel.class);
		when(fieldModel.getPlayerState(attacker)).thenReturn(new PlayerState(PlayerState.STANDING));
		when(game.getFieldModel()).thenReturn(fieldModel);

		GameOptions options = mock(GameOptions.class);
		when(options.getOptionWithDefault(GameOptionId.SNEAKY_GIT_BAN_TO_KO))
			.thenReturn(new GameOptionBoolean(GameOptionId.SNEAKY_GIT_BAN_TO_KO).setValue(false));
		when(game.getOptions()).thenReturn(options);

		sneakyGit = mock(Skill.class);
		SkillFactory skillFactory = mock(SkillFactory.class);
		when(skillFactory.forClass(SneakyGit.class)).thenReturn(sneakyGit);
		doReturn(skillFactory).when(game).getFactory(FactoryType.Factory.SKILL);
		attackerSkills = new HashSet<>();
		when(attacker.getSkillsIncludingTemporaryOnes()).thenAnswer(invocation -> attackerSkills);

		diceInterpreter = mock(DiceInterpreter.class);
		diceInterpreterStatic = mockStatic(DiceInterpreter.class);
		diceInterpreterStatic.when(DiceInterpreter::getInstance).thenReturn(diceInterpreter);

		modification = new OldProChainModification();
	}

	@AfterEach
	void tearDown() {
		diceInterpreterStatic.close();
	}

	@Test
	void offeredForSpottedArmourDoubleEvenIfNoDieCanBreakArmour() {
		givenBestCaseBreaksArmour(false);

		assertTrue(applicable(false, 4, 4));
	}

	@Test
	void notOfferedForArmourDoubleWithSneakyGitIfNoDieCanBreakArmour() {
		attackerSkills.add(sneakyGit);
		givenBestCaseBreaksArmour(false);

		assertFalse(applicable(false, 4, 4));
	}

	@Test
	void offeredForArmourDoubleWithSneakyGitIfADieCanBreakArmour() {
		attackerSkills.add(sneakyGit);
		givenBestCaseBreaksArmour(true);

		assertTrue(applicable(false, 4, 4));
	}

	@Test
	void offeredForBrokenArmourDoubleWithSneakyGit() {
		attackerSkills.add(sneakyGit);

		assertTrue(applicable(true, 5, 5));
	}

	@Test
	void notOfferedForBrokenArmourWithoutDouble() {
		assertFalse(applicable(true, 5, 6));
	}

	@Test
	void offeredForBrokenArmourWithoutDoubleUnderScrutiny() {
		prayerState.addUnderScrutiny(attackerTeam);

		assertTrue(applicable(true, 5, 6));
	}

	@Test
	void notOfferedForHoldingArmourWithoutDoubleUnderScrutinyIfNoDieCanBreakArmour() {
		prayerState.addUnderScrutiny(attackerTeam);
		givenBestCaseBreaksArmour(false);

		assertFalse(applicable(false, 2, 3));
	}

	private void givenBestCaseBreaksArmour(boolean broken) {
		when(diceInterpreter.isArmourBroken(any(), any())).thenReturn(broken);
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
			ATTACKER_ID, EligibilityMode.BUILD);
	}
}
