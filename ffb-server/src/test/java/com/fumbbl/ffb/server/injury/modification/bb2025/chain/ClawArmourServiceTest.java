package com.fumbbl.ffb.server.injury.modification.bb2025.chain;

import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.modifiers.ArmorModifier;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.GameState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClawArmourServiceTest {

	private final ClawArmourService service = new ClawArmourService();

	private GameState gameState;
	private GameOptions options;
	private DiceInterpreter diceInterpreter;
	private InjuryContext injuryContext;
	private ArmorModifier claws;
	private ArmorModifier mightyBlow;
	private ArmorModifier dirtyPlayer;
	private List<Set<ArmorModifier>> breakingModifiers;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		Game game = mock(Game.class);
		options = mock(GameOptions.class);
		when(gameState.getGame()).thenReturn(game);
		when(game.getOptions()).thenReturn(options);

		claws = mock(ArmorModifier.class);
		mightyBlow = mock(ArmorModifier.class);
		dirtyPlayer = mock(ArmorModifier.class);
		injuryContext = new InjuryContext();

		breakingModifiers = Collections.emptyList();
		diceInterpreter = mock(DiceInterpreter.class);
		when(diceInterpreter.isArmourBroken(any(), any())).thenAnswer(invocation -> breakingModifiers
			.contains(new HashSet<>(Arrays.asList(injuryContext.getArmorModifiers()))));
	}

	@Test
	void keepsOnlyClawsWhenClawsAloneBreaksArmourAndClawsDoesNotStack() {
		givenClawsDoesNotStack(true);
		givenArmourBreaksWith(set(claws), set(claws, mightyBlow));

		assertTrue(isArmourBroken(false));
		assertModifiers(claws);
	}

	@Test
	void keepsOnlyClawsWhenClawsAloneBreaksArmourAndClawsStacks() {
		givenClawsDoesNotStack(false);
		givenArmourBreaksWith(set(claws), set(claws, mightyBlow));

		assertTrue(isArmourBroken(false));
		assertModifiers(claws);
	}

	@Test
	void stacksOtherModifiersWithClawsWhenClawsStacks() {
		givenClawsDoesNotStack(false);
		givenArmourBreaksWith(set(claws, mightyBlow));

		assertTrue(isArmourBroken(false));
		assertModifiers(claws, mightyBlow);
	}

	@Test
	void keepsClawsAndOtherModifiersWhenNothingBreaksArmourAndClawsStacks() {
		givenClawsDoesNotStack(false);
		givenArmourBreaksWith();

		assertFalse(isArmourBroken(false));
		assertModifiers(claws, mightyBlow);
	}

	@Test
	void triesOtherModifiersWithoutClawsWhenClawsDoesNotStack() {
		givenClawsDoesNotStack(true);
		givenArmourBreaksWith(set(mightyBlow, dirtyPlayer), set(claws, mightyBlow, dirtyPlayer));

		assertTrue(service.isArmourBroken(gameState, diceInterpreter, injuryContext, claws,
			Arrays.asList(mightyBlow, dirtyPlayer), false));
		assertModifiers(mightyBlow, dirtyPlayer);
	}

	@Test
	void showsOnlyClawsWhenNothingBreaksArmourAndClawsDoesNotStack() {
		givenClawsDoesNotStack(true);
		givenArmourBreaksWith(set(claws, mightyBlow));

		assertFalse(isArmourBroken(false));
		assertModifiers(claws);
	}

	@Test
	void keepsOtherModifiersWithChainsawWhenNothingBreaksArmourAndClawsDoesNotStack() {
		givenClawsDoesNotStack(true);
		givenArmourBreaksWith();

		assertFalse(isArmourBroken(true));
		assertModifiers(mightyBlow);
	}

	@Test
	void replacesModifiersAlreadyInTheContext() {
		givenClawsDoesNotStack(true);
		givenArmourBreaksWith(set(claws));
		injuryContext.addArmorModifier(claws);
		injuryContext.addArmorModifier(mightyBlow);

		assertTrue(isArmourBroken(false));
		assertModifiers(claws);
	}

	private boolean isArmourBroken(boolean chainsaw) {
		return service.isArmourBroken(gameState, diceInterpreter, injuryContext, claws,
			Collections.singletonList(mightyBlow), chainsaw);
	}

	private void givenClawsDoesNotStack(boolean clawsDoesNotStack) {
		when(options.getOptionWithDefault(GameOptionId.CLAW_DOES_NOT_STACK))
			.thenReturn(new GameOptionBoolean(GameOptionId.CLAW_DOES_NOT_STACK).setValue(clawsDoesNotStack));
	}

	@SafeVarargs
	private final void givenArmourBreaksWith(Set<ArmorModifier>... modifierSets) {
		breakingModifiers = Arrays.asList(modifierSets);
	}

	private Set<ArmorModifier> set(ArmorModifier... modifiers) {
		return new HashSet<>(Arrays.asList(modifiers));
	}

	private void assertModifiers(ArmorModifier... expected) {
		assertEquals(set(expected), new HashSet<>(Arrays.asList(injuryContext.getArmorModifiers())));
	}
}
