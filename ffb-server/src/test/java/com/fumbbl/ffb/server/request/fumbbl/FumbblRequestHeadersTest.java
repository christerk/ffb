package com.fumbbl.ffb.server.request.fumbbl;

import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FumbblRequestHeadersTest {

	private final FumbblRequestHeaders headers = new FumbblRequestHeaders();

	@Test
	void returnsAllConfiguredHeaders() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.header.X-Ffb-Key", " secret ");
		properties.setProperty("fumbbl.header.X-Ffb-Server", "live");
		properties.setProperty("fumbbl.base", "http://fumbbl.com");

		Map<String, String> expected = new HashMap<>();
		expected.put("X-Ffb-Key", "secret");
		expected.put("X-Ffb-Server", "live");

		assertEquals(expected, headers.from(properties));
	}

	@Test
	void ignoresEntriesWithoutNameOrValue() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.header.", "secret");
		properties.setProperty("fumbbl.header.X-Ffb-Key", " ");

		assertTrue(headers.from(properties).isEmpty());
	}

	@Test
	void addsBearerTokenWhenOAuthIsEnabled() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.auth.mode", "both");
		properties.setProperty("fumbbl.header.X-Ffb-Key", "secret");
		FumbblOAuthTokenService tokenService = mock(FumbblOAuthTokenService.class);
		when(tokenService.getAccessToken(eq(properties), any())).thenReturn("abc");
		FantasyFootballServer server = server(properties, tokenService);

		Map<String, String> result = headers.from(server);

		assertEquals("Bearer abc", result.get("Authorization"));
		assertEquals("secret", result.get("X-Ffb-Key"));
	}

	@Test
	void omitsBearerTokenWhenNoneIsAvailable() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.auth.mode", "oauth");
		FumbblOAuthTokenService tokenService = mock(FumbblOAuthTokenService.class);
		FantasyFootballServer server = server(properties, tokenService);

		assertFalse(headers.from(server).containsKey("Authorization"));
	}

	@Test
	void doesNotRequestTokenInChallengeMode() {
		Properties properties = new Properties();
		properties.setProperty("fumbbl.auth.mode", "challenge");
		FumbblOAuthTokenService tokenService = mock(FumbblOAuthTokenService.class);
		FantasyFootballServer server = server(properties, tokenService);

		assertTrue(headers.from(server).isEmpty());
		verifyNoInteractions(tokenService);
	}

	private FantasyFootballServer server(Properties properties, FumbblOAuthTokenService tokenService) {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		when(server.getProperties()).thenReturn(properties);
		when(server.getFumbblOAuthTokenService()).thenReturn(tokenService);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		return server;
	}
}
