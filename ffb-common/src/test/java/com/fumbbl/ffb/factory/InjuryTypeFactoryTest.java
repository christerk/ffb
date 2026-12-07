package com.fumbbl.ffb.factory;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.bb2016.Lightning;
import com.fumbbl.ffb.injury.bb2025.BlockProneForSpp;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.mixed.KTMFumbleInjury;
import com.fumbbl.ffb.injury.mixed.PilingOnArmour;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.util.RawScanner;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InjuryTypeFactoryTest {

	private static final Rules[] RULES = {Rules.BB2016, Rules.BB2020, Rules.BB2025};

	private InjuryTypeFactory factory(Rules rules) {
		Game game = mock(Game.class);
		GameOptions options = mock(GameOptions.class);
		when(game.getOptions()).thenReturn(options);
		when(options.getRulesVersion()).thenReturn(rules);
		InjuryTypeFactory factory = new InjuryTypeFactory();
		factory.initialize(game);
		return factory;
	}

	@Test
	void providesEveryInjuryTypeAnnotatedForTheRulesVersion() {
		Set<Class<InjuryType>> injuryTypeClasses = new RawScanner<>(InjuryType.class).getSubclasses();
		assertFalse(injuryTypeClasses.isEmpty());

		for (Rules rules : RULES) {
			InjuryTypeFactory factory = factory(rules);
			int expectedCount = 0;
			for (Class<InjuryType> injuryTypeClass : injuryTypeClasses) {
				String description = rules + " " + injuryTypeClass.getSimpleName();
				InjuryType injuryType = factory.forClass(injuryTypeClass);
				if (isValidFor(injuryTypeClass, rules)) {
					expectedCount++;
					assertNotNull(injuryType, description);
					assertSame(injuryType, factory.forName(injuryType.getName()), description);
				} else {
					assertNull(injuryType, description);
				}
			}
			assertEquals(expectedCount, factory.getInjuryTypes().size(), rules.name());
		}
	}

	@Test
	void restrictsInjuryTypesToTheRulesVersionsUsingThem() {
		assertValidFor(Block.class, Rules.BB2016, Rules.BB2020, Rules.BB2025);
		assertValidFor(PilingOnArmour.class, Rules.BB2016, Rules.BB2020);
		assertValidFor(KTMFumbleInjury.class, Rules.BB2020, Rules.BB2025);
		assertValidFor(Lightning.class, Rules.BB2016);
		assertValidFor(BlockProneForSpp.class, Rules.BB2025);
	}

	@Test
	void rejectsNamesUnknownForTheRulesVersion() {
		String name = new BlockProneForSpp().getName();

		assertThrows(IllegalArgumentException.class, () -> factory(Rules.BB2020).forName(name));
		assertThrows(IllegalArgumentException.class, () -> factory(Rules.BB2025).forName(null));
	}

	private void assertValidFor(Class<? extends InjuryType> injuryTypeClass, Rules... validRules) {
		for (Rules rules : RULES) {
			boolean expected = Arrays.asList(validRules).contains(rules);
			assertEquals(expected, factory(rules).forClass(injuryTypeClass) != null,
				rules + " " + injuryTypeClass.getSimpleName());
		}
	}

	private boolean isValidFor(Class<?> injuryTypeClass, Rules rules) {
		return Arrays.stream(injuryTypeClass.getAnnotationsByType(RulesCollection.class))
			.anyMatch(annotation -> rules.isOrExtends(annotation.value()));
	}
}
