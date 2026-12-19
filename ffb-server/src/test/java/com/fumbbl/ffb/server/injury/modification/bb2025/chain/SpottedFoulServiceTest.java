package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.common.Foul;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.PrayerState;
import com.fumbbl.ffb.skill.bb2025.SneakyGit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpottedFoulServiceTest {

	private static final String ATTACKER_ID = "attacker";

	private final SpottedFoulService service = new SpottedFoulService();

	private Game game;
	private GameState gameState;
	private PrayerState prayerState;
	private Team attackerTeam;
	private GameOptions options;
	private Skill sneakyGit;
	private Set<Skill> attackerSkills;

	@BeforeEach
	void setUp() {
		game = mock(Game.class);
		gameState = mock(GameState.class);
		when(gameState.getGame()).thenReturn(game);
		prayerState = new PrayerState();
		when(gameState.getPrayerState()).thenReturn(prayerState);
		options = mock(GameOptions.class);
		when(game.getOptions()).thenReturn(options);
		givenSneakyGitBanToKo(false);

		sneakyGit = mock(Skill.class);
		SkillFactory skillFactory = mock(SkillFactory.class);
		when(skillFactory.forClass(SneakyGit.class)).thenReturn(sneakyGit);
		doReturn(skillFactory).when(game).getFactory(FactoryType.Factory.SKILL);

		attackerSkills = new HashSet<>();
		Player<?> attacker = mock(Player.class);
		when(attacker.getSkillsIncludingTemporaryOnes()).thenAnswer(invocation -> attackerSkills);
		attackerTeam = mock(Team.class);
		when(attackerTeam.getId()).thenReturn("attackerTeam");
		when(attacker.getTeam()).thenReturn(attackerTeam);
		when(game.getPlayerById(ATTACKER_ID)).thenAnswer(invocation -> attacker);
	}

	@Test
	void armourDoubleOnHoldingArmourIsSpottedWithoutSneakyGit() {
		assertTrue(service.foulSpottedByArmour(gameState, foul(false, roll(4, 4), null)));
	}

	@Test
	void armourDoubleOnHoldingArmourIsNotSpottedWithSneakyGit() {
		givenSneakyGit();

		assertFalse(service.foulSpottedByArmour(gameState, foul(false, roll(4, 4), null)));
	}

	@Test
	void armourDoubleOnHoldingArmourIsSpottedWithSneakyGitWhenBannedToKo() {
		givenSneakyGit();
		givenSneakyGitBanToKo(true);

		assertTrue(service.foulSpottedByArmour(gameState, foul(false, roll(4, 4), null)));
	}

	@Test
	void armourDoubleOnBrokenArmourIsSpottedWithSneakyGit() {
		givenSneakyGit();

		assertTrue(service.foulSpottedByArmour(gameState, foul(true, roll(5, 5), roll(2, 3))));
	}

	@Test
	void armourWithoutDoubleIsNotSpotted() {
		assertFalse(service.foulSpottedByArmour(gameState, foul(true, roll(4, 5), roll(2, 3))));
	}

	@Test
	void armourPartIgnoresInjuryDouble() {
		assertFalse(service.foulSpottedByArmour(gameState, foul(true, roll(4, 5), roll(3, 3))));
	}

	@Test
	void injuryDoubleOnBrokenArmourIsSpotted() {
		givenSneakyGit();

		assertTrue(service.foulSpottedByInjury(foul(true, roll(4, 5), roll(3, 3))));
	}

	@Test
	void injuryPartIgnoresArmourDouble() {
		assertFalse(service.foulSpottedByInjury(foul(true, roll(5, 5), roll(2, 3))));
	}

	@Test
	void injuryRollIsNotSpottedWhenArmourHolds() {
		assertFalse(service.foulSpottedByInjury(foul(false, roll(2, 3), roll(3, 3))));
	}

	@Test
	void doublesAreNotSpottedForOtherInjuryTypes() {
		InjuryContext context = context(new Block(), true, roll(5, 5), roll(3, 3));

		assertFalse(service.foulSpottedByArmour(gameState, context));
		assertFalse(service.foulSpottedByInjury(context));
	}

	@Test
	void refereeSpotsArmourOrInjuryDouble() {
		assertTrue(service.spottedByDice(game, foul(true, roll(5, 5), roll(2, 3)), true));
		assertTrue(service.spottedByDice(game, foul(true, roll(4, 5), roll(3, 3)), true));
		assertFalse(service.spottedByDice(game, foul(false, roll(4, 4), null), true));
		assertFalse(service.spottedByDice(game, foul(true, roll(4, 5), roll(2, 3)), false));
	}

	@Test
	void brokenArmourWithoutDoubleIsSpottedUnderScrutiny() {
		prayerState.addUnderScrutiny(attackerTeam);

		assertTrue(service.foulSpottedByArmour(gameState, foul(true, roll(4, 5), roll(2, 3))));
		assertTrue(service.armourBrokenUnderScrutiny(gameState, foul(true, roll(4, 5), roll(2, 3))));
	}

	@Test
	void holdingArmourIsNotSpottedUnderScrutiny() {
		prayerState.addUnderScrutiny(attackerTeam);

		assertFalse(service.foulSpottedByArmour(gameState, foul(false, roll(2, 3), null)));
	}

	@Test
	void underScrutinyOnlyCountsForFoulsInTheChain() {
		prayerState.addUnderScrutiny(attackerTeam);

		assertFalse(service.foulSpottedByArmour(gameState, context(new Block(), true, roll(4, 5), roll(2, 3))));
	}

	private void givenSneakyGit() {
		attackerSkills.add(sneakyGit);
	}

	private void givenSneakyGitBanToKo(boolean enabled) {
		when(options.getOptionWithDefault(GameOptionId.SNEAKY_GIT_BAN_TO_KO))
			.thenReturn(new GameOptionBoolean(GameOptionId.SNEAKY_GIT_BAN_TO_KO).setValue(enabled));
	}

	private InjuryContext foul(boolean armourBroken, int[] armourRoll, int[] injuryRoll) {
		return context(new Foul(), armourBroken, armourRoll, injuryRoll);
	}

	private InjuryContext context(InjuryType injuryType, boolean armourBroken, int[] armourRoll,
		int[] injuryRoll) {
		InjuryContext context = new InjuryContext();
		context.setAttackerId(ATTACKER_ID);
		context.setInjuryType(injuryType);
		context.setArmorBroken(armourBroken);
		context.setArmorRoll(armourRoll);
		context.setInjuryRoll(injuryRoll);
		return context;
	}

	private int[] roll(int first, int second) {
		return new int[]{first, second};
	}
}
