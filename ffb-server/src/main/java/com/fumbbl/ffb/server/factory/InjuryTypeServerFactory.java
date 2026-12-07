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

import com.eclipsesource.json.JsonObject;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

/**
 * Creates server injury types when restoring them from json.
 * <p>
 * Server injury types are identified by the name of the {@link InjuryType} they wrap and the rules version of the game.
 * Several server injury types may wrap the same injury type (e.g. a bomb with or without Mighty Blow), the
 * {@link Scanner} picks the one valid for the rules version according to their {@link RulesCollection} annotations.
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
	 * Creates the server injury type wrapping the given injury type class, using its default constructor.
	 *
	 * @return the server injury type or null if there is none for the given class
	 */
	public InjuryTypeServer<?> forClass(Class<? extends InjuryType> injuryTypeClass) {
		Class<?> serverType = serverTypes.get(injuryTypeClass);
		return serverType != null ? instantiate(serverType) : null;
	}

	/**
	 * Restores the constructor arguments written by {@link InjuryTypeServer#addStateTo(JsonObject)}.
	 */
	public void initState(InjuryTypeServer<?> injuryType, JsonObject state) {
		injuryType.initStateFrom(game, state);
	}

	private InjuryTypeServer<?> instantiate(Class<?> serverType) {
		try {
			return (InjuryTypeServer<?>) serverType.getConstructor().newInstance();
		} catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
			throw new FantasyFootballException("Could not create injury type " + serverType.getName(), e);
		}
	}

	/**
	 * Determines the {@link InjuryType} class a server injury type class wraps by resolving the type argument of its
	 * generic superclasses.
	 *
	 * @throws FantasyFootballException if the wrapped injury type cannot be determined
	 */
	Class<?> wrappedInjuryType(Class<?> serverType) {
		Type type = serverType.getGenericSuperclass();
		while (type != null) {
			Class<?> rawType;
			if (type instanceof ParameterizedType) {
				ParameterizedType parameterizedType = (ParameterizedType) type;
				Type argument = parameterizedType.getActualTypeArguments()[0];
				if (argument instanceof Class && InjuryType.class.isAssignableFrom((Class<?>) argument)) {
					return (Class<?>) argument;
				}
				rawType = (Class<?>) parameterizedType.getRawType();
			} else if (type instanceof Class) {
				rawType = (Class<?>) type;
			} else {
				break;
			}
			type = rawType.getGenericSuperclass();
		}
		throw new FantasyFootballException("Could not determine the injury type wrapped by " + serverType.getName());
	}

	@Override
	public void initialize(Game game) {
		this.game = game;
		serverTypes.clear();
		new Scanner<>(InjuryTypeServer.class).getSubclasses(game.getOptions(), this::wrappedInjuryType)
			.forEach(serverType -> serverTypes.put(wrappedInjuryType(serverType), serverType));
	}
}
