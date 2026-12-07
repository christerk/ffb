package com.fumbbl.ffb.util;

import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.GameOptions;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScannerTest {

	@Test
	void subclassesByKeyMatchTheSubclassInstancesForEachRulesVersion() {
		Scanner<InjuryType> scanner = new Scanner<>(InjuryType.class);

		for (Rules rules : new Rules[]{Rules.BB2016, Rules.BB2020, Rules.BB2025}) {
			GameOptions options = mock(GameOptions.class);
			when(options.getRulesVersion()).thenReturn(rules);

			Set<Class<?>> expected = scanner.getSubclassInstances(options).stream()
				.map(InjuryType::getClass).collect(Collectors.toSet());
			Set<Class<?>> classes = new HashSet<>(scanner.getSubclasses(options, cls -> name(cls)));

			assertFalse(classes.isEmpty(), rules.name());
			assertEquals(expected, classes, rules.name());
		}
	}

	private String name(Class<InjuryType> cls) {
		try {
			return cls.getConstructor().newInstance().getName();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
