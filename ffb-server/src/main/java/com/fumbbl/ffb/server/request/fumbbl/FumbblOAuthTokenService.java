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
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Obtains and caches an OAuth access token for this server via the client credentials grant and renews it before it
 * expires. If the token endpoint handed out a refresh token, renewal tries the refresh token grant first and falls
 * back to the client credentials grant.
 * <p>
 * One instance is shared by the server, all methods are thread safe.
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

	@FunctionalInterface
	public interface TokenEndpoint {
		String post(String url, Map<String, String> formParameters, Map<String, String> headers) throws IOException;
	}

	private final TokenEndpoint endpoint;
	private final LongSupplier clock;

	private String credentialsKey;
	private String accessToken;
	private String refreshToken;
	private long expiresAt;
	private long retryNotBefore;

	public FumbblOAuthTokenService() {
		this(UtilServerHttpClient::postForm, System::currentTimeMillis);
	}

	public FumbblOAuthTokenService(TokenEndpoint endpoint, LongSupplier clock) {
		this.endpoint = endpoint;
		this.clock = clock;
	}

	/**
	 * @param properties server properties holding client id, secret and token url
	 * @param errorHandler receives the cause if a token could not be obtained
	 * @return a valid access token or {@code null} if none is configured or none could be obtained
	 */
	public synchronized String getAccessToken(Properties properties, Consumer<Exception> errorHandler) {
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
		if (!key.equals(credentialsKey)) {
			invalidate();
			credentialsKey = key;
		}

		long now = clock.getAsLong();
		if (accessToken != null && now < expiresAt - EXPIRY_MARGIN_MS) {
			return accessToken;
		}

		if (now >= retryNotBefore) {
			try {
				requestToken(tokenUrl, clientId, clientSecret, new FumbblRequestHeaders().from(properties));
				retryNotBefore = 0;
			} catch (IOException | RuntimeException e) {
				retryNotBefore = now + FAILURE_BACKOFF_MS;
				errorHandler.accept(e);
			}
		}

		// an old token is still fine as long as it has not actually expired
		return (accessToken != null && clock.getAsLong() < expiresAt) ? accessToken : null;
	}

	/**
	 * Drops the cached token, the next call requests a new one.
	 */
	public synchronized void invalidate() {
		accessToken = null;
		refreshToken = null;
		expiresAt = 0;
		retryNotBefore = 0;
	}

	private void requestToken(String tokenUrl, String clientId, String clientSecret, Map<String, String> headers)
		throws IOException {
		JsonObject response = null;
		if (refreshToken != null) {
			Map<String, String> parameters = new LinkedHashMap<>();
			parameters.put("grant_type", "refresh_token");
			parameters.put("refresh_token", refreshToken);
			parameters.put("client_id", clientId);
			parameters.put("client_secret", clientSecret);
			try {
				response = post(tokenUrl, parameters, headers);
			} catch (IOException | RuntimeException e) {
				// refresh token rejected or expired, fall back to the client credentials grant
				refreshToken = null;
			}
		}
		if (response == null) {
			Map<String, String> parameters = new LinkedHashMap<>();
			parameters.put("grant_type", "client_credentials");
			parameters.put("client_id", clientId);
			parameters.put("client_secret", clientSecret);
			response = post(tokenUrl, parameters, headers);
		}

		long expiresInMs = response.getLong("expires_in", 0L) * 1000L;
		accessToken = response.getString("access_token", null);
		expiresAt = clock.getAsLong() + (expiresInMs > 0 ? expiresInMs : DEFAULT_LIFETIME_MS);
		String newRefreshToken = response.getString("refresh_token", null);
		if (StringTool.isProvided(newRefreshToken)) {
			refreshToken = newRefreshToken;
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
			throw new IOException("Fumbbl token endpoint " + tokenUrl + " returned no access token (grant "
				+ parameters.get("grant_type") + ", error: " + object.getString("error", "none") + ")");
		}
		return object;
	}
}
