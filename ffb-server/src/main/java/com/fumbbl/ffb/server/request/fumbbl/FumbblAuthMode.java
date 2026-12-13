package com.fumbbl.ffb.server.request.fumbbl;

import com.fumbbl.ffb.server.IServerProperty;

import java.util.Locale;
import java.util.Properties;

/**
 * How this server authenticates itself against Fumbbl.
 * <p>
 * Read from {@link IServerProperty#FUMBBL_AUTH_MODE} on every request, so it can be switched at runtime
 * (admin command {@code authmode}).
 */
public enum FumbblAuthMode {

	/**
	 * Legacy challenge/response with {@code fumbbl.user} and {@code fumbbl.password} only.
	 */
	CHALLENGE(true, false),
	/**
	 * Challenge/response plus OAuth bearer token, for the transition period.
	 */
	BOTH(true, true),
	/**
	 * OAuth bearer token (client credentials) only.
	 */
	OAUTH(false, true);

	private final boolean challenge;
	private final boolean oauth;

	FumbblAuthMode(boolean challenge, boolean oauth) {
		this.challenge = challenge;
		this.oauth = oauth;
	}

	public boolean usesChallenge() {
		return challenge;
	}

	public boolean usesOAuth() {
		return oauth;
	}

	public String getName() {
		return name().toLowerCase(Locale.ROOT);
	}

	/**
	 * @return the matching mode or {@code null} if the value is unknown.
	 */
	public static FumbblAuthMode forName(String name) {
		if (name == null) {
			return null;
		}
		for (FumbblAuthMode mode : values()) {
			if (mode.getName().equalsIgnoreCase(name.trim())) {
				return mode;
			}
		}
		return null;
	}

	/**
	 * @return the configured mode, {@link #CHALLENGE} if none or an unknown value is configured.
	 */
	public static FumbblAuthMode from(Properties properties) {
		FumbblAuthMode mode = properties != null ? forName(properties.getProperty(IServerProperty.FUMBBL_AUTH_MODE)) : null;
		return mode != null ? mode : CHALLENGE;
	}
}
