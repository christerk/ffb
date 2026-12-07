package com.fumbbl.ffb.factory;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.util.Scanner;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Provides the injury types valid for the rules version of the game, as given by their {@link RulesCollection}
 * annotations.
 *
 * @author Kalimar
 */
@FactoryType(FactoryType.Factory.INJURY_TYPE)
@RulesCollection(Rules.COMMON)
public class InjuryTypeFactory implements INamedObjectFactory {

	private final Map<String, InjuryType> injuryTypes = new HashMap<>();
	private final Map<Class<? extends InjuryType>, InjuryType> injuryTypeMap = new HashMap<>();

	public Collection<InjuryType> getInjuryTypes() {
		return injuryTypes.values();
	}

	private void addInjuryType(InjuryType injuryType) {
		injuryTypes.put(injuryType.getName().toLowerCase(), injuryType);
		injuryTypeMap.put(injuryType.getClass(), injuryType);
	}

	public InjuryType forName(String name) {
		if (name != null && injuryTypes.containsKey(name.toLowerCase())) {
			return injuryTypes.get(name.toLowerCase());
		}

		throw new IllegalArgumentException("InjuryType '" + name + "' is unknown");
	}

	public InjuryType forClass(Class<? extends InjuryType> c) {
		return injuryTypeMap.get(c);
	}

	@Override
	public void initialize(Game game) {
		injuryTypes.clear();
		injuryTypeMap.clear();
		new Scanner<>(InjuryType.class).getSubclassInstances(game.getOptions()).forEach(this::addInjuryType);
	}
}
