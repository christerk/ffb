package com.fumbbl.ffb.server.factory;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FactoryType.Factory;
import com.fumbbl.ffb.FantasyFootballException;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.INamedObjectFactory;
import com.fumbbl.ffb.factory.InjuryTypeFactory;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.util.Scanner;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;

/**
 * Creates server injury types when restoring them from json.
 * <p>
 * Server injury types are identified by the name of the {@link InjuryType} they wrap and the rules version of the game.
 * Several server injury types may wrap the same injury type (e.g. a bomb with or without Mighty Blow), the
 * {@link Scanner} picks the one valid for the rules version according to their {@link RulesCollection} annotations,
 * keyed by the name of the injury type created by their default constructor.
 *
 * @author Kalimar
 */
@FactoryType(FactoryType.Factory.INJURY_TYPE_SERVER)
@RulesCollection(Rules.COMMON)
public class InjuryTypeServerFactory implements INamedObjectFactory {

	private final Map<Class<?>, Class<?>> serverTypes = new HashMap<>();
	private Game game;

	/**
	 * Creates the server injury type wrapping the injury type with the given name, using its default constructor.
	 *
	 * @throws IllegalArgumentException if the name is not known for the rules version of the game
	 */
	public InjuryTypeServer<?> forName(String name) {
		InjuryTypeFactory injuryTypeFactory = game.getFactory(Factory.INJURY_TYPE);
		return forClass(injuryTypeFactory.forName(name).getClass());
	}

	/**
	 * Creates the server injury type wrapping the given injury type class, using its default constructor. If there is
	 * none for the class itself, the one for its closest superclass is used (e.g. a foul with chainsaw is handled by the
	 * server injury type for fouls).
	 *
	 * @return the server injury type or null if there is none for the given class
	 */
	public InjuryTypeServer<?> forClass(Class<? extends InjuryType> injuryTypeClass) {
		for (Class<?> cls = injuryTypeClass; cls != null && InjuryType.class.isAssignableFrom(cls); cls = cls.getSuperclass()) {
			Class<?> serverType = serverTypes.get(cls);
			if (serverType != null) {
				return instantiate(serverType);
			}
		}
		return null;
	}

	private InjuryTypeServer<?> instantiate(Class<?> serverType) {
		try {
			return (InjuryTypeServer<?>) serverType.getConstructor().newInstance();
		} catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
			throw new FantasyFootballException("Could not create injury type " + serverType.getName(), e);
		}
	}

	@Override
	public void initialize(Game game) {
		this.game = game;
		serverTypes.clear();
		new Scanner<>(InjuryTypeServer.class).getSubclassInstances(game.getOptions())
			.forEach(serverType -> serverTypes.put(serverType.injuryType().getClass(), serverType.getClass()));
	}
}
