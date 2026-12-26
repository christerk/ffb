package com.fumbbl.ffb.server.factory;

import com.fumbbl.ffb.FactoryType.Factory;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InjuryTypeFactory;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.bb2025.DropDodgeForSpp;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.common.Bomb;
import com.fumbbl.ffb.injury.common.DropDodge;
import com.fumbbl.ffb.injury.common.DropJump;
import com.fumbbl.ffb.injury.common.ThrowARock;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServerSerializer;
import com.fumbbl.ffb.server.injury.injuryType.bb2016.InjuryTypeBomb;
import com.fumbbl.ffb.server.injury.injuryType.bb2016.InjuryTypeThrowARock;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeDropDodgeForSpp;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeDropJumpForSpp;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeStab;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeCrowdPush;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeDropDodge;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeDropGFI;
import com.fumbbl.ffb.server.injury.injuryType.mixed.InjuryTypeBlock;
import com.fumbbl.ffb.server.injury.injuryType.mixed.InjuryTypeBombWithModifier;
import com.fumbbl.ffb.server.injury.injuryType.mixed.InjuryTypeDropJump;
import com.fumbbl.ffb.server.injury.injuryType.mixed.InjuryTypeFoul;
import com.fumbbl.ffb.server.injury.injuryType.mixed.InjuryTypeThrowARockStalling;
import com.fumbbl.ffb.util.Scanner;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifies that server injury types serialized by steps and contexts can be restored per rules version, including
 * their members.
 */
class InjuryTypeServerFactoryTest {

	private static final String DIVING_TACKLER_ID = "divingTackler";
	private static final String ARM_BAR_PLAYER_ID = "armBarPlayer";

	private final InjuryTypeServerSerializer serializer = new InjuryTypeServerSerializer();

	private Game game;
	private InjuryTypeFactory injuryTypeFactory;
	private Player<?> divingTackler;
	private Player<?> armBarPlayer;
	private IFactorySource source;

	private void setUp(Rules rulesVersion) {
		game = mock(Game.class);
		GameOptions options = mock(GameOptions.class);
		when(game.getOptions()).thenReturn(options);
		when(options.getRulesVersion()).thenReturn(rulesVersion);

		divingTackler = player(DIVING_TACKLER_ID);
		armBarPlayer = player(ARM_BAR_PLAYER_ID);

		injuryTypeFactory = new InjuryTypeFactory();
		injuryTypeFactory.initialize(game);
		doReturn(injuryTypeFactory).when(game).getFactory(Factory.INJURY_TYPE);

		InjuryTypeServerFactory factory = new InjuryTypeServerFactory();
		factory.initialize(game);

		source = mock(IFactorySource.class);
		when(source.forContext(any())).thenReturn(source);
		doReturn(factory).when(source).getFactory(Factory.INJURY_TYPE_SERVER);
		doReturn(injuryTypeFactory).when(source).getFactory(Factory.INJURY_TYPE);
	}

	private Player<?> player(String id) {
		Player<?> player = mock(Player.class);
		when(player.getId()).thenReturn(id);
		doReturn(player).when(game).getPlayerById(id);
		return player;
	}

	@Test
	void restoresServerInjuryTypesSerializedByBb2016Steps() {
		setUp(Rules.BB2016);

		assertRoundTrip(new InjuryTypeCrowdPush());
		assertRoundTrip(new InjuryTypeDropGFI());
		assertRoundTrip(new InjuryTypeDropDodge());
		assertRoundTrip(new InjuryTypeDropJump());
	}

	@Test
	void restoresServerInjuryTypesSerializedByBb2020Steps() {
		setUp(Rules.BB2020);

		assertRoundTrip(new InjuryTypeCrowdPush());
		assertRoundTrip(new InjuryTypeDropGFI());
		assertEquals(DIVING_TACKLER_ID, divingTacklerId(assertRoundTrip(new InjuryTypeDropDodge(divingTackler))));
		assertEquals(DIVING_TACKLER_ID, divingTacklerId(assertRoundTrip(new InjuryTypeDropJump(divingTackler))));
	}

	@Test
	void restoresServerInjuryTypesSerializedByBb2025Steps() {
		setUp(Rules.BB2025);

		assertRoundTrip(new InjuryTypeCrowdPush());
		assertRoundTrip(new InjuryTypeDropGFI());
		assertFalse(IServerJsonOption.USE_ARM_BAR_MODIFIERS.getFrom(source, assertRoundTrip(new InjuryTypeDropDodge(false))));
		assertEquals(ARM_BAR_PLAYER_ID, IServerJsonOption.ARM_BAR_PLAYER_ID.getFrom(source, assertRoundTrip(new InjuryTypeDropDodgeForSpp(armBarPlayer, false))));
		assertTrue(IServerJsonOption.ARM_BAR_CHOICE.getFrom(source, assertRoundTrip(new InjuryTypeDropDodgeForSpp(armBarPlayer, true))));
		assertRoundTrip(new com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeDropJump());
		assertEquals(ARM_BAR_PLAYER_ID, IServerJsonOption.ARM_BAR_PLAYER_ID.getFrom(source, assertRoundTrip(new InjuryTypeDropJumpForSpp(armBarPlayer, false))));
		assertTrue(IServerJsonOption.ARM_BAR_CHOICE.getFrom(source, assertRoundTrip(new InjuryTypeDropJumpForSpp(armBarPlayer, true))));
	}

	@Test
	void resolvesBb2025CopiesByNameOnlyForBb2025() {
		String[] names = {new Block().getName(), new DropJump().getName()};
		String bb2025Name = new DropDodgeForSpp().getName();

		for (Rules rules : new Rules[]{Rules.BB2016, Rules.BB2020, Rules.BB2025}) {
			setUp(rules);
			InjuryTypeServerFactory factory = source.getFactory(Factory.INJURY_TYPE_SERVER);
			for (String name : names) {
				InjuryTypeServer<?> serverType = factory.forName(name);
				if (rules == Rules.BB2025) {
					assertTrue(serverType.getClass().getPackage().getName().endsWith(".bb2025"), rules + " " + name);
				} else if (serverType != null) {
					assertFalse(serverType.getClass().getPackage().getName().endsWith(".bb2025"), rules + " " + name);
				}
			}
			if (rules == Rules.BB2025) {
				assertSame(InjuryTypeDropDodgeForSpp.class, factory.forName(bb2025Name).getClass());
			} else {
				assertThrows(IllegalArgumentException.class, () -> factory.forName(bb2025Name), rules.name());
			}
		}
	}

	@Test
	void restoresDropDodgeWithoutStateUsingDefaults() {
		setUp(Rules.BB2025);

		JsonObject restoredState = assertRoundTrip(new InjuryTypeDropDodge());

		assertTrue(IServerJsonOption.USE_ARM_BAR_MODIFIERS.getFrom(source, restoredState));
		assertNull(divingTacklerId(restoredState));
	}

	@Test
	void restoresLegacyJsonContainingOnlyTheInjuryTypeName() {
		setUp(Rules.BB2020);
		JsonObject json = new JsonObject();
		IServerJsonOption.INJURY_TYPE_SERVER.addTo(json, new InjuryTypeDropDodge(divingTackler));

		InjuryTypeServer<?> restored = serializer.getFrom(source, json);

		assertSame(InjuryTypeDropDodge.class, restored.getClass());
		assertEquals(new DropDodge().getName(), restored.getName());
	}

	@Test
	void writesNoClassNames() {
		setUp(Rules.BB2025);
		JsonObject withState = new JsonObject();
		serializer.addTo(withState, new InjuryTypeDropJumpForSpp(armBarPlayer, false));
		JsonObject withoutMembers = new JsonObject();
		serializer.addTo(withoutMembers, new InjuryTypeCrowdPush());

		assertFalse(withState.toString().contains("com.fumbbl"), withState.toString());
		assertFalse(withoutMembers.toString().contains("com.fumbbl"), withoutMembers.toString());
		assertEquals(ARM_BAR_PLAYER_ID, IServerJsonOption.ARM_BAR_PLAYER_ID.getFrom(source, IServerJsonOption.INJURY_TYPE_SERVER_STATE.getFrom(source, withState)));
		assertEquals(Arrays.asList(IServerJsonOption.INJURY_TYPE_SERVER.getKey(), IServerJsonOption.INJURY_TYPE_SERVER_STATE.getKey()),
			withoutMembers.names());
	}

	@Test
	void ignoresClassNamesWrittenByEarlierVersions() {
		setUp(Rules.BB2025);
		JsonObject json = new JsonObject();
		serializer.addTo(json, new InjuryTypeDropJumpForSpp(armBarPlayer, false));
		IServerJsonOption.INJURY_TYPE_SERVER_STATE.getFrom(source, json)
			.add("injuryTypeServerClass", "com.fumbbl.ffb.server.injury.injuryType.InjuryTypeDropJump");

		InjuryTypeServer<?> restored = serializer.getFrom(source, json);

		assertSame(InjuryTypeDropJumpForSpp.class, restored.getClass());
		assertEquals(ARM_BAR_PLAYER_ID, IServerJsonOption.ARM_BAR_PLAYER_ID.getFrom(source, state(restored)));
	}

	@Test
	void restoresNullInjuryType() {
		setUp(Rules.BB2025);
		JsonObject json = new JsonObject();

		serializer.addTo(json, null);

		assertNull(serializer.getFrom(source, json));
	}

	@Test
	void resolvesServerTypeWrappingTheSameInjuryTypeByRulesVersion() {
		setUp(Rules.BB2016);
		InjuryTypeServerFactory factory = source.getFactory(Factory.INJURY_TYPE_SERVER);
		assertSame(InjuryTypeBomb.class, factory.forClass(Bomb.class).getClass());
		assertSame(InjuryTypeThrowARock.class, factory.forClass(ThrowARock.class).getClass());

		for (Rules rules : new Rules[]{Rules.BB2020, Rules.BB2025}) {
			setUp(rules);
			factory = source.getFactory(Factory.INJURY_TYPE_SERVER);
			assertSame(InjuryTypeBombWithModifier.class, factory.forClass(Bomb.class).getClass(), rules.name());
			assertSame(InjuryTypeThrowARockStalling.class, factory.forClass(ThrowARock.class).getClass(), rules.name());
		}
	}

	@Test
	void everyInjuryTypeHasOneMostSpecificServerTypePerRulesVersion() {
		Set<Class<InjuryTypeServer>> serverTypes = new Scanner<>(InjuryTypeServer.class).getSubclasses();

		for (Rules rules : new Rules[]{Rules.BB2016, Rules.BB2020, Rules.BB2025}) {
			Map<Class<?>, List<Class<?>>> byInjuryType = serverTypes.stream()
				.filter(serverType -> isValidFor(serverType, rules))
				.collect(Collectors.groupingBy(this::wrappedInjuryType));
			byInjuryType.forEach((injuryType, candidates) -> {
				int maxLevel = candidates.stream().mapToInt(this::hierarchyLevel).max().orElse(0);
				assertEquals(1, candidates.stream().filter(candidate -> hierarchyLevel(candidate) == maxLevel).count(),
					rules + " " + injuryType.getSimpleName() + ": " + candidates);
			});
		}
	}

	@Test
	void resolvesEveryInjuryTypeNameWithoutAmbiguity() {
		for (Rules rules : new Rules[]{Rules.BB2016, Rules.BB2020, Rules.BB2025}) {
			setUp(rules);
			InjuryTypeServerFactory factory = source.getFactory(Factory.INJURY_TYPE_SERVER);
			for (InjuryType injuryType : injuryTypeFactory.getInjuryTypes()) {
				String description = rules + " " + injuryType.getName();
				InjuryTypeServer<?> serverType = factory.forName(injuryType.getName());
				if (serverType != null) {
					// variants like a foul with chainsaw are handled by the server type of their superclass
					assertTrue(serverType.injuryType().getClass().isAssignableFrom(injuryType.getClass()), description);
				}
			}
		}
	}

	@Test
	void everyServerInjuryTypeIsAnnotatedWithRulesVersions() {
		Set<Class<InjuryTypeServer>> serverTypes = new Scanner<>(InjuryTypeServer.class).getSubclasses();
		assertFalse(serverTypes.isEmpty());

		for (Class<InjuryTypeServer> serverType : serverTypes) {
			assertTrue(serverType.getAnnotationsByType(RulesCollection.class).length > 0, serverType.getName());
		}
	}

	@Test
	void serverInjuryTypesAreOnlyValidWhereTheirInjuryTypeIs() {
		Set<Class<InjuryTypeServer>> serverTypes = new Scanner<>(InjuryTypeServer.class).getSubclasses();

		for (Rules rules : new Rules[]{Rules.BB2016, Rules.BB2020, Rules.BB2025}) {
			setUp(rules);
			for (Class<InjuryTypeServer> serverType : serverTypes) {
				if (isValidFor(serverType, rules)) {
					Class<? extends InjuryType> injuryTypeClass = wrappedInjuryType(serverType);
					assertNotNull(injuryTypeFactory.forClass(injuryTypeClass), rules + " " + serverType.getName());
				}
			}
		}
	}

	@Test
	void restoresEveryServerInjuryTypeCreatedByItsDefaultConstructor() {
		for (Rules rules : new Rules[]{Rules.BB2016, Rules.BB2020, Rules.BB2025}) {
			setUp(rules);
			Collection<InjuryTypeServer> serverTypes =
				new Scanner<>(InjuryTypeServer.class).getSubclassInstances(game.getOptions());
			assertFalse(serverTypes.isEmpty(), rules.name());
			serverTypes.forEach(this::assertRoundTrip);
		}
	}

	@Test
	void restoresBlockMembers() {
		for (Rules rules : new Rules[]{Rules.BB2020, Rules.BB2025}) {
			setUp(rules);
			InjuryTypeServer<?> block = rules == Rules.BB2025
				? new com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeBlock(
				com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeBlock.Mode.DO_NOT_USE_MODIFIERS, false)
				: new InjuryTypeBlock(InjuryTypeBlock.Mode.DO_NOT_USE_MODIFIERS, false);

			JsonObject state = assertRoundTrip(block);

			assertEquals(InjuryTypeBlock.Mode.DO_NOT_USE_MODIFIERS.name(), IServerJsonOption.INJURY_TYPE_SERVER_MODE.getFrom(source, state));
			assertFalse(IServerJsonOption.ALLOW_ATTACKER_CHAINSAW.getFrom(source, state));
		}
	}

	@Test
	void restoresFoulWithChainsaw() {
		setUp(Rules.BB2020);
		assertTrue(assertRestored(new InjuryTypeFoul(true)).isChainsaw());
		assertFalse(assertRestored(new InjuryTypeFoul(false)).isChainsaw());
		assertTrue(assertRestored(new com.fumbbl.ffb.server.injury.injuryType.bb2020.InjuryTypeFoulForSpp(true)).isChainsaw());

		setUp(Rules.BB2025);
		assertTrue(assertRestored(new com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeFoul(true)).isChainsaw());
		assertTrue(assertRestored(new com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeFoulForSpp(true)).isChainsaw());
	}

	@Test
	void restoresStabMembers() {
		setUp(Rules.BB2025);

		InjuryTypeStab restored = (InjuryTypeStab) assertRestored(new InjuryTypeStab(false, true));

		assertFalse(restored.isUseInjuryModifiers());
		assertTrue(IServerJsonOption.ADD_DEFENDER_CHAINSAW.getFrom(source, state(restored)));
		assertFalse(restored.injuryType().failedArmourPlacesProne());
	}

	@Test
	void restoresFailedArmourPlacesProneAndInjuryContext() {
		setUp(Rules.BB2025);
		InjuryTypeDropGFI injuryType = new InjuryTypeDropGFI();
		injuryType.setFailedArmourPlacesProne(false);
		injuryType.injuryContext().setDefenderId(DIVING_TACKLER_ID);
		injuryType.injuryContext().setArmorRoll(new int[]{3, 4});
		injuryType.injuryContext().setArmorBroken(true);

		InjuryTypeServer<?> restored = assertRestored(injuryType);

		assertFalse(restored.injuryType().failedArmourPlacesProne());
		assertEquals(DIVING_TACKLER_ID, restored.injuryContext().getDefenderId());
		assertArrayEquals(new int[]{3, 4}, restored.injuryContext().getArmorRoll());
		assertTrue(restored.injuryContext().isArmorBroken());
	}

	@Test
	void rejectsUnknownInjuryTypeName() {
		setUp(Rules.BB2025);
		InjuryTypeServerFactory factory = source.getFactory(Factory.INJURY_TYPE_SERVER);

		assertThrows(IllegalArgumentException.class, () -> factory.forName("unknown"));
	}

	/**
	 * @return the state of the restored injury type
	 */
	private JsonObject assertRoundTrip(InjuryTypeServer<?> injuryType) {
		return state(assertRestored(injuryType));
	}

	private InjuryTypeServer<?> assertRestored(InjuryTypeServer<?> injuryType) {
		JsonObject json = new JsonObject();
		serializer.addTo(json, injuryType);

		InjuryTypeServer<?> restored = serializer.getFrom(source, JsonValue.readFrom(json.toString()).asObject());

		assertNotNull(restored, injuryType.getClass().getSimpleName());
		assertNotSame(injuryType, restored);
		assertSame(injuryType.getClass(), restored.getClass());
		assertEquals(injuryType.getName(), restored.getName());
		assertSame(injuryType.injuryType().getClass(), restored.injuryType().getClass());
		assertEquals(state(injuryType), state(restored), injuryType.getClass().getSimpleName());
		return restored;
	}

	private JsonObject state(InjuryTypeServer<?> injuryType) {
		return injuryType.toJsonValue();
	}

	private Class<? extends InjuryType> wrappedInjuryType(Class<?> serverType) {
		try {
			return ((InjuryTypeServer<?>) serverType.getConstructor().newInstance()).injuryType().getClass();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(serverType.getName(), e);
		}
	}

	private boolean isValidFor(Class<?> serverType, Rules rules) {
		return Arrays.stream(serverType.getAnnotationsByType(RulesCollection.class))
			.anyMatch(annotation -> rules.isOrExtends(annotation.value()));
	}

	private int hierarchyLevel(Class<?> serverType) {
		return Arrays.stream(serverType.getAnnotationsByType(RulesCollection.class))
			.mapToInt(annotation -> annotation.value().getHierarchyLevel())
			.max().orElse(0);
	}

	private String divingTacklerId(JsonObject state) {
		return IServerJsonOption.DIVING_TACKLER_ID.getFrom(source, state);
	}
}
