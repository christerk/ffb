package com.fumbbl.ffb.server.request.fumbbl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FumbblOAuthTokenServiceTest {

	private final List<Map<String, String>> requests = new ArrayList<>();
	private final List<String> urls = new ArrayList<>();
	private final List<Map<String, String>> requestHeaders = new ArrayList<>();
	private final Deque<Object> responses = new ArrayDeque<>();
	private final List<Exception> errors = new ArrayList<>();
	private long now = 1_000_000L;

	private FumbblOAuthTokenService service;
	private Properties properties;

	@BeforeEach
	void setUp() {
		service = new FumbblOAuthTokenService((url, parameters, headers) -> {
			urls.add(url);
			requests.add(new HashMap<>(parameters));
			requestHeaders.add(headers);
			Object response = responses.poll();
			if (response instanceof IOException) {
				throw (IOException) response;
			}
			return (String) response;
		}, () -> now);
		properties = new Properties();
		properties.setProperty("fumbbl.base", "https://fumbbl.com");
		properties.setProperty("fumbbl.oauth.token", "api/oauth/token");
		properties.setProperty("fumbbl.oauth.clientId", "ffb");
		properties.setProperty("fumbbl.oauth.clientSecret", "secret");
	}

	private String token() {
		return service.getAccessToken(properties, errors::add);
	}

	@Test
	void requestsTokenWithClientCredentials() {
		responses.add("{\"access_token\":\"abc\",\"expires_in\":3600,\"token_type\":\"Bearer\"}");

		assertEquals("abc", token());

		assertEquals("https://fumbbl.com/api/oauth/token", urls.get(0));
		assertEquals("client_credentials", requests.get(0).get("grant_type"));
		assertEquals("ffb", requests.get(0).get("client_id"));
		assertEquals("secret", requests.get(0).get("client_secret"));
		assertTrue(errors.isEmpty());
	}

	@Test
	void passesConfiguredStaticHeadersToTokenEndpoint() {
		properties.setProperty("fumbbl.header.X-Ffb-Key", "key");
		responses.add("{\"access_token\":\"abc\",\"expires_in\":3600}");

		token();

		assertEquals("key", requestHeaders.get(0).get("X-Ffb-Key"));
	}

	@Test
	void reusesTokenUntilShortlyBeforeExpiry() {
		responses.add("{\"access_token\":\"abc\",\"expires_in\":3600}");
		responses.add("{\"access_token\":\"def\",\"expires_in\":3600}");

		token();
		now += 3_600_000L - FumbblOAuthTokenService.EXPIRY_MARGIN_MS - 1;
		assertEquals("abc", token());
		assertEquals(1, requests.size());

		now += 1;
		assertEquals("def", token());
		assertEquals(2, requests.size());
	}

	@Test
	void keepsUnexpiredTokenIfRenewalFails() {
		responses.add("{\"access_token\":\"abc\",\"expires_in\":3600}");
		responses.add(new IOException("down"));

		token();
		now += 3_600_000L - FumbblOAuthTokenService.EXPIRY_MARGIN_MS;
		assertEquals("abc", token());
		assertEquals(1, errors.size());

		now += FumbblOAuthTokenService.EXPIRY_MARGIN_MS;
		assertNull(token());
	}

	@Test
	void backsOffAfterFailure() {
		responses.add("{\"error\":\"invalid_client\"}");
		responses.add("{\"access_token\":\"abc\",\"expires_in\":3600}");

		assertNull(token());
		assertNull(token());
		assertEquals(1, requests.size());
		assertEquals(1, errors.size());
		assertTrue(errors.get(0).getMessage().contains("invalid_client"));

		now += FumbblOAuthTokenService.FAILURE_BACKOFF_MS;
		assertEquals("abc", token());
	}

	@Test
	void usesDefaultLifetimeWithoutExpiresIn() {
		responses.add("{\"access_token\":\"abc\"}");
		responses.add("{\"access_token\":\"def\"}");

		token();
		now += FumbblOAuthTokenService.DEFAULT_LIFETIME_MS - FumbblOAuthTokenService.EXPIRY_MARGIN_MS;
		assertEquals("def", token());
	}

	@Test
	void requestsNewTokenWhenCredentialsChange() {
		responses.add("{\"access_token\":\"abc\",\"expires_in\":3600}");
		responses.add("{\"access_token\":\"def\",\"expires_in\":3600}");

		token();
		properties.setProperty("fumbbl.oauth.clientSecret", "rotated");

		assertEquals("def", token());
		assertEquals("rotated", requests.get(1).get("client_secret"));
	}

	@Test
	void reportsMissingConfiguration() {
		properties.remove("fumbbl.oauth.clientSecret");

		assertNull(token());
		assertTrue(requests.isEmpty());
		assertEquals(1, errors.size());
	}

	@Test
	void reportsInvalidResponse() {
		responses.add("<html>oops</html>");

		assertNull(token());
		assertEquals(1, errors.size());
	}

	@Test
	void parsesExpiresInGivenAsString() {
		responses.add("{\"access_token\":\"abc\",\"expires_in\":\"3600\"}");

		assertEquals("abc", token());
		now += 3_600_000L - FumbblOAuthTokenService.EXPIRY_MARGIN_MS - 1;
		assertEquals("abc", token());
		assertEquals(1, requests.size());
		assertTrue(errors.isEmpty());
	}

	@Test
	void usesDefaultLifetimeForUnparsableExpiresIn() {
		responses.add("{\"access_token\":\"abc\",\"expires_in\":\"soon\"}");

		assertEquals("abc", token());
		now += FumbblOAuthTokenService.DEFAULT_LIFETIME_MS - FumbblOAuthTokenService.EXPIRY_MARGIN_MS - 1;
		assertEquals("abc", token());
		assertEquals(1, requests.size());
		assertTrue(errors.isEmpty());
	}

	@Test
	void doesNotBlockCallerWithValidTokenWhileRenewing() throws Exception {
		CountDownLatch renewalStarted = new CountDownLatch(1);
		CountDownLatch releaseRenewal = new CountDownLatch(1);
		AtomicInteger calls = new AtomicInteger();
		service = new FumbblOAuthTokenService((url, parameters, headers) -> {
			if (calls.incrementAndGet() == 1) {
				return "{\"access_token\":\"abc\",\"expires_in\":3600}";
			}
			renewalStarted.countDown();
			awaitQuietly(releaseRenewal);
			return "{\"access_token\":\"def\",\"expires_in\":3600}";
		}, () -> now);

		assertEquals("abc", token());
		now += 3_600_000L - FumbblOAuthTokenService.EXPIRY_MARGIN_MS;

		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			Future<String> renewing = executor.submit(this::token);
			assertTrue(renewalStarted.await(5, TimeUnit.SECONDS));

			// the renewal hangs, but the still valid token is handed out without waiting for it
			assertEquals("abc", token());
			assertFalse(renewing.isDone());

			releaseRenewal.countDown();
			assertEquals("def", renewing.get(5, TimeUnit.SECONDS));
			assertEquals("def", token());
			assertEquals(2, calls.get());
		} finally {
			releaseRenewal.countDown();
			executor.shutdownNow();
		}
	}

	@Test
	void callersWithoutTokenWaitForTheRenewalInFlight() throws Exception {
		CountDownLatch requestStarted = new CountDownLatch(1);
		CountDownLatch releaseRequest = new CountDownLatch(1);
		AtomicInteger calls = new AtomicInteger();
		service = new FumbblOAuthTokenService((url, parameters, headers) -> {
			calls.incrementAndGet();
			requestStarted.countDown();
			awaitQuietly(releaseRequest);
			return "{\"access_token\":\"abc\",\"expires_in\":3600}";
		}, () -> now);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<String> first = executor.submit(this::token);
			assertTrue(requestStarted.await(5, TimeUnit.SECONDS));
			Future<String> second = executor.submit(this::token);

			releaseRequest.countDown();
			assertEquals("abc", first.get(5, TimeUnit.SECONDS));
			assertEquals("abc", second.get(5, TimeUnit.SECONDS));
			assertEquals(1, calls.get());
		} finally {
			releaseRequest.countDown();
			executor.shutdownNow();
		}
	}

	private static void awaitQuietly(CountDownLatch latch) {
		try {
			latch.await(10, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
