package com.fumbbl.ffb.server.request.fumbbl;

import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.IServerProperty;
import com.fumbbl.ffb.util.StringTool;

import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

public class FumbblRequestHeaders {

	public static final String AUTHORIZATION = "Authorization";

	/**
	 * @return the configured static headers plus, if OAuth is enabled, the bearer token of this server
	 */
	public Map<String, String> from(FantasyFootballServer server) {
		Properties properties = server.getProperties();
		Map<String, String> headers = from(properties);
		if (FumbblAuthMode.from(properties).usesOAuth()) {
			String token = server.getFumbblOAuthTokenService().getAccessToken(properties,
				e -> server.getDebugLog().logWithOutGameId(e));
			if (StringTool.isProvided(token)) {
				headers.put(AUTHORIZATION, "Bearer " + token);
			}
		}
		return headers;
	}

	/**
	 * @return the static headers configured via {@link IServerProperty#FUMBBL_HEADER_PREFIX}
	 */
	public Map<String, String> from(Properties properties) {
		Map<String, String> headers = new TreeMap<>();
		if (properties == null) {
			return headers;
		}
		for (String key : properties.stringPropertyNames()) {
			if (!key.startsWith(IServerProperty.FUMBBL_HEADER_PREFIX)) {
				continue;
			}
			String name = key.substring(IServerProperty.FUMBBL_HEADER_PREFIX.length()).trim();
			String value = properties.getProperty(key).trim();
			if (StringTool.isProvided(name) && StringTool.isProvided(value)) {
				headers.put(name, value);
			}
		}
		return headers;
	}
}
