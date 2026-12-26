package com.fumbbl.ffb.factory;

import com.fumbbl.ffb.inducement.Card;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.modifiers.CatchContext;
import com.fumbbl.ffb.modifiers.InterceptionContext;
import com.fumbbl.ffb.modifiers.InterceptionModifier;
import com.fumbbl.ffb.modifiers.InterceptionModifierCollection;
import com.fumbbl.ffb.modifiers.ModifierAggregator;
import com.fumbbl.ffb.modifiers.ModifierType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InterceptionModifierFactoryTest {

	private static final String NERVES_OF_STEEL = "Nerves of Steel";

	private final InterceptionModifierFactory factory = new InterceptionModifierFactory() {
		@Override
		protected int numberOfTacklezones(InterceptionContext context) {
			return 2;
		}

		@Override
		protected boolean isAffectedByDisturbingPresence(InterceptionContext context) {
			return false;
		}
	};
	private Game game;
	private Player<?> player;

	@BeforeEach
	void setUp() {
		game = mock(Game.class, RETURNS_DEEP_STUBS);
		when(game.getTurnDataHome().getInducementSet().getActiveCards()).thenReturn(new Card[0]);
		when(game.getTurnDataHome().getInducementSet().getDeactivatedCards()).thenReturn(new Card[0]);
		when(game.getTurnDataAway().getInducementSet().getActiveCards()).thenReturn(new Card[0]);
		when(game.getTurnDataAway().getInducementSet().getDeactivatedCards()).thenReturn(new Card[0]);
		player = mock(Player.class);
		when(player.hasSkillProperty(any())).thenCallRealMethod();
	}

	private Set<InterceptionModifier> findModifiers(Skill skill, InterceptionModifierCollection collection) {
		skill.postConstruct();
		when(player.getSkillsIncludingTemporaryOnes()).thenReturn(Collections.singleton(skill));
		factory.setModifierCollection(collection);
		return factory.findModifiers(new InterceptionContext(game, player, PassResult.ACCURATE, false));
	}

	private boolean hasTacklezones(Set<InterceptionModifier> modifiers) {
		return modifiers.stream().anyMatch(modifier -> modifier.getType() == ModifierType.TACKLEZONE);
	}

	private boolean hasNervesOfSteel(Set<InterceptionModifier> modifiers) {
		return modifiers.stream().anyMatch(modifier -> NERVES_OF_STEEL.equals(modifier.getName()));
	}

	@Test
	void nervesOfSteelDoesNotAffectInterceptions() {
		Set<InterceptionModifier> modifiers = findModifiers(new com.fumbbl.ffb.skill.bb2025.NervesOfSteel(),
			new com.fumbbl.ffb.modifiers.bb2025.InterceptionModifierCollection());
		assertFalse(hasNervesOfSteel(modifiers));
		assertEquals(5, modifiers.stream().mapToInt(InterceptionModifier::getModifier).sum());
	}

	@Test
	void nervesOfSteelStillIgnoresTacklezonesWhenCatching() {
		findModifiers(new com.fumbbl.ffb.skill.bb2025.NervesOfSteel(),
			new com.fumbbl.ffb.modifiers.bb2025.InterceptionModifierCollection());
		CatchContext context = mock(CatchContext.class);
		when(context.getPlayer()).thenAnswer(invocation -> player);
		assertFalse(new CatchModifierFactory().isAffectedByTackleZones(context));
	}

	@Test
	void nervesOfSteelIgnoresTacklezonesWhenInterceptingIn2020() {
		Set<InterceptionModifier> modifiers = findModifiers(new com.fumbbl.ffb.skill.bb2020.NervesOfSteel(),
			new com.fumbbl.ffb.modifiers.bb2020.InterceptionModifierCollection());
		assertFalse(hasTacklezones(modifiers));
		assertTrue(hasNervesOfSteel(modifiers));
	}

	@Test
	void nervesOfSteelIgnoresTacklezonesWhenInterceptingIn2016() {
		Set<InterceptionModifier> modifiers = findModifiers(new com.fumbbl.ffb.skill.bb2016.NervesOfSteel(),
			new com.fumbbl.ffb.modifiers.bb2016.InterceptionModifierCollection());
		assertFalse(hasTacklezones(modifiers));
		assertTrue(hasNervesOfSteel(modifiers));
	}

	@Test
	void modifierOfOlderReportsCanStillBeResolvedByName() {
		Skill skill = new com.fumbbl.ffb.skill.bb2025.NervesOfSteel();
		findModifiers(skill, new com.fumbbl.ffb.modifiers.bb2025.InterceptionModifierCollection());
		factory.modifierAggregator = mock(ModifierAggregator.class);
		when(factory.modifierAggregator.getInterceptionModifiers())
			.thenReturn(Collections.singleton(skill.getInterceptionModifiers().iterator().next()));
		assertNotNull(factory.forName(NERVES_OF_STEEL));
	}
}
