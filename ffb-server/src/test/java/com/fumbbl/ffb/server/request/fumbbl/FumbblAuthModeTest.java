package com.fumbbl.ffb.server.request.fumbbl;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FumbblAuthModeTest {

	@Test
	void defaultsToChallenge() {
		assertEquals(FumbblAuthMode.CHALLENGE, FumbblAuthMode.from(new Properties()));
		assertEquals(FumbblAuthMode.CHALLENGE, FumbblAuthMode.from(null));
	}

	@Test
	void unknownValueFallsBackToChallenge() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.auth.mode", "magic");

		assertEquals(FumbblAuthMode.CHALLENGE, FumbblAuthMode.from(properties));
		assertNull(FumbblAuthMode.forName("magic"));
	}

	@Test
	void parsesConfiguredModeCaseInsensitive() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.auth.mode", " Both ");

		assertEquals(FumbblAuthMode.BOTH, FumbblAuthMode.from(properties));
	}

	@Test
	void modesSelectMechanisms() {
		assertTrue(FumbblAuthMode.CHALLENGE.usesChallenge());
		assertFalse(FumbblAuthMode.CHALLENGE.usesOAuth());
		assertTrue(FumbblAuthMode.BOTH.usesChallenge());
		assertTrue(FumbblAuthMode.BOTH.usesOAuth());
		assertFalse(FumbblAuthMode.OAUTH.usesChallenge());
		assertTrue(FumbblAuthMode.OAUTH.usesOAuth());
	}
}
