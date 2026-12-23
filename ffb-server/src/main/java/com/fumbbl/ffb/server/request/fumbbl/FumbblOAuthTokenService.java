package com.fumbbl.ffb.server.request.fumbbl;

import com.fumbbl.ffb.server.IServerProperty;
import com.fumbbl.ffb.server.ServerUrlProperty;
import com.fumbbl.ffb.server.util.UtilServerHttpClient;
import com.fumbbl.ffb.util.StringTool;

import com.eclipsesource.json.Json;
import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Obtains and caches an OAuth access token for this server via the client credentials grant and renews it before it
 * expires ({@code expires_in}).
 * <p>
 * One instance is shared by the server, all methods are thread safe. The token endpoint is never called while holding
 * the lock, so a slow endpoint does not block callers that still hold a valid token.
 */
public class FumbblOAuthTokenService {

	/**
	 * Renew a token this long before it expires, so requests never carry a token that runs out in flight.
	 */
	static final long EXPIRY_MARGIN_MS = 60_000L;
	/**
	 * Assumed lifetime if the token endpoint does not send {@code expires_in}.
	 */
	static final long DEFAULT_LIFETIME_MS = 10 * 60_000L;
	/**
	 * Wait this long after a failed token request before asking the endpoint again.
	 */
	static final long FAILURE_BACKOFF_MS = 30_000L;
	/**
	 * Longest time a caller without a usable token waits for a renewal another caller has in flight.
	 */
	static final long MAX_WAIT_MS = 2L * UtilServerHttpClient.TOKEN_REQUEST_TIMEOUT;

	@FunctionalInterface
	public interface TokenEndpoint {
		String post(String url, Map<String, String> formParameters, Map<String, String> headers) throws IOException;
	}

	private static final class IssuedToken {
		private final String accessToken;
		private final long expiresAt;

		private IssuedToken(String accessToken, long expiresAt) {
			this.accessToken = accessToken;
			this.expiresAt = expiresAt;
		}
	}

	private final TokenEndpoint endpoint;
	private final LongSupplier clock;

	private String credentialsKey;
	private String accessToken;
	private long expiresAt;
	private long retryNotBefore;
	private boolean refreshing;

	public FumbblOAuthTokenService() {
		this(UtilServerHttpClient::postForm, System::currentTimeMillis);
	}

	public FumbblOAuthTokenService(TokenEndpoint endpoint, LongSupplier clock) {
		this.endpoint = endpoint;
		this.clock = clock;
	}

	/**
	 * Returns the cached token or renews it.
	 * <p>
	 * The token endpoint is called outside of the lock and only by one caller at a time: while a renewal is in flight
	 * other callers get the old token if it has not actually expired yet, otherwise they wait for the renewal, but at
	 * most {@link #MAX_WAIT_MS}.
	 *
	 * @param properties server properties holding client id, secret and token url
	 * @param errorHandler receives the cause if a token could not be obtained
	 * @return a valid access token or {@code null} if none is configured or none could be obtained
	 */
	public String getAccessToken(Properties properties, Consumer<Exception> errorHandler) {
		String clientId = properties.getProperty(IServerProperty.FUMBBL_OAUTH_CLIENT_ID);
		String clientSecret = properties.getProperty(IServerProperty.FUMBBL_OAUTH_CLIENT_SECRET);
		String tokenUrl = ServerUrlProperty.FUMBBL_OAUTH_TOKEN.url(properties);
		if (!StringTool.isProvided(clientId) || !StringTool.isProvided(clientSecret)
			|| !StringTool.isProvided(properties.getProperty(ServerUrlProperty.FUMBBL_OAUTH_TOKEN.getPathKey()))) {
			errorHandler.accept(new IllegalStateException("Fumbbl OAuth is enabled but "
				+ IServerProperty.FUMBBL_OAUTH_CLIENT_ID + ", " + IServerProperty.FUMBBL_OAUTH_CLIENT_SECRET + " or "
				+ ServerUrlProperty.FUMBBL_OAUTH_TOKEN.getPathKey() + " is not configured"));
			return null;
		}

		String key = tokenUrl + '\n' + clientId + '\n' + clientSecret;
		long requestedAt;
		synchronized (this) {
			if (!key.equals(credentialsKey)) {
				invalidate();
				credentialsKey = key;
			}
			// waiting is measured in real time, the injectable clock only decides about token validity
			long waitUntilNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(MAX_WAIT_MS);
			while (true) {
				long now = clock.getAsLong();
				if (accessToken != null && now < expiresAt - EXPIRY_MARGIN_MS) {
					return accessToken;
				}
				if (!refreshing) {
					if (now < retryNotBefore) {
						return usableToken(now);
					}
					refreshing = true;
					requestedAt = now;
					break;
				}
				if (!key.equals(credentialsKey)) {
					// credentials were changed by another caller while this one was waiting
					return null;
				}
				// someone else is renewing: an old token is still fine as long as it has not actually expired
				String usableToken = usableToken(now);
				long remainingMs = TimeUnit.NANOSECONDS.toMillis(waitUntilNanos - System.nanoTime());
				if (usableToken != null || remainingMs <= 0) {
					return usableToken;
				}
				try {
					wait(remainingMs);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					return null;
				}
			}
		}

		IssuedToken issuedToken = null;
		Exception failure = null;
		try {
			issuedToken = requestToken(tokenUrl, clientId, clientSecret, new FumbblRequestHeaders().from(properties));
		} catch (IOException | RuntimeException e) {
			failure = e;
		} finally {
			synchronized (this) {
				refreshing = false;
				// credentials may have changed while the request was in flight, then the result is stale
				if (key.equals(credentialsKey)) {
					if (issuedToken != null) {
						accessToken = issuedToken.accessToken;
						expiresAt = issuedToken.expiresAt;
						retryNotBefore = 0;
					} else {
						retryNotBefore = requestedAt + FAILURE_BACKOFF_MS;
					}
				}
				notifyAll();
			}
		}

		if (failure != null) {
			errorHandler.accept(failure);
		}

		synchronized (this) {
			return key.equals(credentialsKey) ? usableToken(clock.getAsLong()) : null;
		}
	}

	/**
	 * Drops the cached token, the next call requests a new one.
	 */
	public synchronized void invalidate() {
		accessToken = null;
		expiresAt = 0;
		retryNotBefore = 0;
	}

	private String usableToken(long now) {
		return (accessToken != null && now < expiresAt) ? accessToken : null;
	}

	private IssuedToken requestToken(String tokenUrl, String clientId, String clientSecret, Map<String, String> headers)
		throws IOException {
		Map<String, String> parameters = new LinkedHashMap<>();
		parameters.put("grant_type", "client_credentials");
		parameters.put("client_id", clientId);
		parameters.put("client_secret", clientSecret);
		JsonObject response = post(tokenUrl, parameters, headers);

		long expiresInMs = expiresInMs(response.get("expires_in"));
		return new IssuedToken(response.getString("access_token", null),
			clock.getAsLong() + (expiresInMs > 0 ? expiresInMs : DEFAULT_LIFETIME_MS));
	}

	/**
	 * Reads {@code expires_in} leniently: some token endpoints send it as a string or with decimals.
	 *
	 * @return the lifetime in milliseconds or {@code 0} if it is missing or not a number
	 */
	private long expiresInMs(JsonValue expiresIn) {
		if (expiresIn == null) {
			return 0;
		}
		String seconds;
		if (expiresIn.isNumber()) {
			seconds = expiresIn.toString();
		} else if (expiresIn.isString()) {
			seconds = expiresIn.asString().trim();
		} else {
			return 0;
		}
		try {
			return (long) (Double.parseDouble(seconds) * 1000L);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private JsonObject post(String tokenUrl, Map<String, String> parameters, Map<String, String> headers)
		throws IOException {
		String body = endpoint.post(tokenUrl, parameters, headers);
		JsonValue json = StringTool.isProvided(body) ? Json.parse(body) : null;
		if (json == null || !json.isObject()) {
			throw new IOException("Fumbbl token endpoint " + tokenUrl + " returned no JSON object");
		}
		JsonObject object = json.asObject();
		JsonValue token = object.get("access_token");
		if (token == null || !token.isString() || !StringTool.isProvided(token.asString())) {
			throw new IOException("Fumbbl token endpoint " + tokenUrl + " returned no access token (error: "
				+ object.getString("error", "none") + ")");
		}
		return object;
	}
}
