package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.server.IServerJsonOption;

import com.eclipsesource.json.JsonObject;

/**
 * Writes and restores server injury types including their members, see {@link InjuryTypeServer#toJsonValue()}.
 * <p>
 * Only the name of the wrapped injury type is written to identify the server injury type, together with the rules
 * version of the game it determines the server injury type class. No class names are stored, so server injury types
 * can be renamed or moved without breaking stored games.
 */
public class InjuryTypeServerSerializer {

	public void addTo(JsonObject jsonObject, InjuryTypeServer<?> injuryType) {
		IServerJsonOption.INJURY_TYPE_SERVER.addTo(jsonObject, injuryType);
		if (injuryType != null) {
			IServerJsonOption.INJURY_TYPE_SERVER_STATE.addTo(jsonObject, injuryType.toJsonValue());
		}
	}

	public InjuryTypeServer<?> getFrom(IFactorySource source, JsonObject jsonObject) {
		InjuryTypeServer<?> injuryType = (InjuryTypeServer<?>) IServerJsonOption.INJURY_TYPE_SERVER.getFrom(source, jsonObject);
		JsonObject state = IServerJsonOption.INJURY_TYPE_SERVER_STATE.getFrom(source, jsonObject);
		if (injuryType != null && state != null) {
			injuryType.initFrom(source, state);
		}
		return injuryType;
	}
}
