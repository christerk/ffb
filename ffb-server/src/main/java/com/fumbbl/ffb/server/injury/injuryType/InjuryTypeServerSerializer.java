package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.FactoryType.Factory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.factory.InjuryTypeServerFactory;

import com.eclipsesource.json.JsonObject;

/**
 * Writes and restores server injury types including their constructor state.
 * <p>
 * Only the name of the wrapped injury type is written to identify the server injury type, together with the rules
 * version of the game it determines the server injury type class. No class names are stored, so server injury types
 * can be renamed or moved without breaking stored games.
 */
public class InjuryTypeServerSerializer {

	public void addTo(JsonObject jsonObject, InjuryTypeServer<?> injuryType) {
		IServerJsonOption.INJURY_TYPE_SERVER.addTo(jsonObject, injuryType);
		if (injuryType != null) {
			JsonObject state = new JsonObject();
			injuryType.addStateTo(state);
			if (!state.isEmpty()) {
				IServerJsonOption.INJURY_TYPE_SERVER_STATE.addTo(jsonObject, state);
			}
		}
	}

	public InjuryTypeServer<?> getFrom(IFactorySource source, JsonObject jsonObject) {
		InjuryTypeServer<?> injuryType = (InjuryTypeServer<?>) IServerJsonOption.INJURY_TYPE_SERVER.getFrom(source, jsonObject);
		if (injuryType != null && IServerJsonOption.INJURY_TYPE_SERVER_STATE.isDefinedIn(jsonObject)) {
			InjuryTypeServerFactory factory = source.forContext(Factory.INJURY_TYPE_SERVER.context)
				.getFactory(Factory.INJURY_TYPE_SERVER);
			factory.initState(injuryType, IServerJsonOption.INJURY_TYPE_SERVER_STATE.getFrom(source, jsonObject));
		}
		return injuryType;
	}
}
