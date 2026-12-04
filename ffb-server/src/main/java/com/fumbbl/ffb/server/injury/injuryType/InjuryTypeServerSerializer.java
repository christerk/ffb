package com.fumbbl.ffb.server.injury.injuryType;

import com.fumbbl.ffb.FactoryType.Factory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.factory.InjuryTypeServerFactory;

import com.eclipsesource.json.JsonObject;

/**
 * Writes and restores server injury types including their concrete class and constructor state.
 * <p>
 * The injury type name is still written under its legacy key, so json written before the state was added can be
 * restored by name.
 */
public class InjuryTypeServerSerializer {

	public void addTo(JsonObject jsonObject, InjuryTypeServer<?> injuryType) {
		IServerJsonOption.INJURY_TYPE_SERVER.addTo(jsonObject, injuryType);
		if (injuryType != null) {
			JsonObject state = new JsonObject();
			injuryType.addStateTo(state);
			IServerJsonOption.INJURY_TYPE_SERVER_STATE.addTo(jsonObject, state);
		}
	}

	public InjuryTypeServer<?> getFrom(IFactorySource source, JsonObject jsonObject) {
		if (IServerJsonOption.INJURY_TYPE_SERVER_STATE.isDefinedIn(jsonObject)) {
			InjuryTypeServerFactory factory = source.forContext(Factory.INJURY_TYPE_SERVER.context)
				.getFactory(Factory.INJURY_TYPE_SERVER);
			InjuryTypeServer<?> injuryType = factory.forState(IServerJsonOption.INJURY_TYPE_SERVER_STATE.getFrom(source, jsonObject));
			if (injuryType != null) {
				return injuryType;
			}
		}
		return (InjuryTypeServer<?>) IServerJsonOption.INJURY_TYPE_SERVER.getFrom(source, jsonObject);
	}
}
