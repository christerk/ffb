package com.fumbbl.ffb.server.factory;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FantasyFootballException;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.INamedObjectFactory;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.InjuryTypeConstants;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.util.Scanner;

import com.eclipsesource.json.JsonObject;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Creates server injury types when restoring them from json.
 * <p>
 * Several server injury types may wrap the same {@link InjuryType} (e.g. a bomb with or without Mighty Blow), so
 * lookups by name or injury type class only consider server types valid for the rules version of the game. Server
 * types without a {@link RulesCollection} annotation are valid for all rules versions, an annotated type takes
 * precedence over less specific ones.
 *
 * @author Kalimar
 */
@FactoryType(FactoryType.Factory.INJURY_TYPE_SERVER)
@RulesCollection(Rules.COMMON)
public class InjuryTypeServerFactory implements INamedObjectFactory {

	private final Map<String, InjuryType> injuryTypes;

	private final Map<Class<?>, List<Class<?>>> serverTypesByInjuryType = new HashMap<>();
	private final Map<String, Class<?>> serverTypesByClassName = new HashMap<>();
	private Game game;
	private Rules rulesVersion;

	public InjuryTypeServerFactory() {
		injuryTypes = new HashMap<>();

		try {
			Field[] fields = InjuryTypeConstants.class.getFields();
			for (Field field : fields) {
				int modifiers = field.getModifiers();
				if (Modifier.isStatic(modifiers) && InjuryType.class.isAssignableFrom(field.getType())) {
					InjuryType injuryType = (InjuryType) field.get(null);
					injuryTypes.put(injuryType.getName().toLowerCase(), injuryType);
				}
			}
		} catch (IllegalArgumentException | IllegalAccessException e) {
			throw new FantasyFootballException("Could not initialize injury type factory", e);
		}
	}

	/**
	 * Creates the server injury type wrapping the injury type with the given name, using its default constructor.
	 */
	public InjuryTypeServer<?> forName(String name) {
		if (name != null && injuryTypes.containsKey(name.toLowerCase())) {
			return forClass(injuryTypes.get(name.toLowerCase()).getClass());
		}

		throw new IllegalArgumentException("InjuryType '" + name + "' is unknown");
	}

	/**
	 * Creates the server injury type wrapping the given injury type class, using its default constructor.
	 *
	 * @return the server injury type or null if there is none for the given class
	 * @throws IllegalArgumentException if several server injury types are equally valid for the rules version
	 */
	public InjuryTypeServer<?> forClass(Class<? extends InjuryType> injuryTypeClass) {
		Class<?> serverType = serverType(injuryTypeClass);
		return serverType != null ? instantiate(serverType) : null;
	}

	/**
	 * Restores a server injury type from the state written by {@link InjuryTypeServer#addStateTo(JsonObject)}.
	 *
	 * @return the restored server injury type or null if the state does not name a known server injury type
	 */
	public InjuryTypeServer<?> forState(JsonObject state) {
		String className = IServerJsonOption.INJURY_TYPE_SERVER_CLASS.getFrom(game.getRules(), state);
		Class<?> serverType = className != null ? serverTypesByClassName.get(className) : null;
		if (serverType == null) {
			return null;
		}
		InjuryTypeServer<?> injuryType = instantiate(serverType);
		injuryType.initStateFrom(game, state);
		return injuryType;
	}

	private Class<?> serverType(Class<?> injuryTypeClass) {
		List<Class<?>> candidates = serverTypesByInjuryType.getOrDefault(injuryTypeClass, Collections.emptyList()).stream()
			.filter(this::isValidForRulesVersion)
			.collect(Collectors.toList());

		if (candidates.isEmpty()) {
			return null;
		}

		int maxLevel = candidates.stream().mapToInt(this::hierarchyLevel).max().orElse(0);
		List<Class<?>> mostSpecific = candidates.stream()
			.filter(candidate -> hierarchyLevel(candidate) == maxLevel)
			.sorted(Comparator.comparing(Class::getName))
			.collect(Collectors.toList());

		if (mostSpecific.size() > 1) {
			throw new IllegalArgumentException("InjuryType '" + injuryTypeClass.getSimpleName()
				+ "' is ambiguous for rules version " + rulesVersion + ": " + mostSpecific);
		}

		return mostSpecific.get(0);
	}

	private boolean isValidForRulesVersion(Class<?> serverType) {
		RulesCollection[] annotations = serverType.getAnnotationsByType(RulesCollection.class);
		return annotations.length == 0
			|| (rulesVersion != null && Arrays.stream(annotations).anyMatch(annotation -> rulesVersion.isOrExtends(annotation.value())));
	}

	private int hierarchyLevel(Class<?> serverType) {
		return Arrays.stream(serverType.getAnnotationsByType(RulesCollection.class))
			.mapToInt(annotation -> annotation.value().getHierarchyLevel())
			.max().orElse(Rules.COMMON.getHierarchyLevel());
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
	 */
	private Class<?> wrappedInjuryType(Class<?> serverType) {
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
				return null;
			}
			type = rawType.getGenericSuperclass();
		}
		return null;
	}

	@Override
	public void initialize(Game game) {
		this.game = game;
		rulesVersion = game.getOptions().getRulesVersion();
		serverTypesByInjuryType.clear();
		serverTypesByClassName.clear();

		for (Class<?> serverType : new Scanner<>(InjuryTypeServer.class).getSubclasses()) {
			if (Modifier.isAbstract(serverType.getModifiers())) {
				continue;
			}
			Class<?> injuryTypeClass = wrappedInjuryType(serverType);
			if (injuryTypeClass != null) {
				serverTypesByInjuryType.computeIfAbsent(injuryTypeClass, key -> new ArrayList<>()).add(serverType);
				serverTypesByClassName.put(serverType.getName(), serverType);
			}
		}
	}
}
