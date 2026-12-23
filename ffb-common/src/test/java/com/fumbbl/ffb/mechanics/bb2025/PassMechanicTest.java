package com.fumbbl.ffb.mechanics.bb2025;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.PassingDistance;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.modifiers.PassModifier;
import com.fumbbl.ffb.modifiers.StatBasedRollModifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PassMechanicTest {

	private static final FieldCoordinate THROWER_COORDINATE = new FieldCoordinate(5, 5);
	private static final FieldCoordinate BLOCKER_COORDINATE = new FieldCoordinate(4, 5);
	private static final FieldCoordinate MARKER_COORDINATE = new FieldCoordinate(6, 5);

	private final PassMechanic mechanic = new PassMechanic();

	private Game game;
	private Player<?> thrower;
	private ActingPlayer actingPlayer;

	@BeforeEach
	void setUp() {
		Team homeTeam = mock(Team.class);
		Team awayTeam = mock(Team.class);

		thrower = mockPlayer("thrower", awayTeam);
		Player<?> blocker = mockPlayer("blocker", homeTeam);
		Player<?> marker = mockPlayer("marker", homeTeam);

		FieldModel fieldModel = mock(FieldModel.class);
		doCallRealMethod().when(fieldModel)
			.findAdjacentCoordinates(any(FieldCoordinate.class), any(FieldCoordinateBounds.class), anyInt(), anyBoolean());
		when(fieldModel.getPlayerCoordinate(thrower)).thenReturn(THROWER_COORDINATE);
		doReturn(blocker).when(fieldModel).getPlayer(BLOCKER_COORDINATE);
		doReturn(marker).when(fieldModel).getPlayer(MARKER_COORDINATE);
		when(fieldModel.getPlayerState(blocker)).thenReturn(new PlayerState(PlayerState.MOVING));
		when(fieldModel.getPlayerState(marker)).thenReturn(new PlayerState(PlayerState.STANDING));

		actingPlayer = mock(ActingPlayer.class);
		when(actingPlayer.getPlayerId()).thenReturn("blocker");

		game = mock(Game.class);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getTeamHome()).thenReturn(homeTeam);
		when(game.getTeamAway()).thenReturn(awayTeam);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(game.getTurnMode()).thenReturn(TurnMode.DUMP_OFF);
	}

	@Test
	void dumpOffCountsTacklezoneOfBlockerWhoStoodUp() {
		when(actingPlayer.isStandingUp()).thenReturn(true);

		assertEquals(2, mechanic.passModifiers(game, thrower));
	}

	@Test
	void dumpOffCountsTacklezoneOfStandingBlocker() {
		when(actingPlayer.isStandingUp()).thenReturn(false);

		assertEquals(2, mechanic.passModifiers(game, thrower));
	}

	@Test
	void modifiedOneIsInaccurate() {
		assertEquals(PassResult.INACCURATE, evaluate(4, PassingDistance.LONG_BOMB, 0, false));
		assertEquals(PassResult.INACCURATE, evaluate(2, PassingDistance.QUICK_PASS, 1, false));
	}

	@Test
	void modifiedOneIsInaccurateForBombs() {
		assertEquals(PassResult.INACCURATE, evaluate(2, PassingDistance.SHORT_PASS, 0, true));
	}

	@Test
	void modifiedZeroOrLowerIsFumble() {
		assertEquals(PassResult.FUMBLE, evaluate(3, PassingDistance.LONG_BOMB, 0, false));
		assertEquals(PassResult.FUMBLE, evaluate(2, PassingDistance.LONG_BOMB, 0, false));
		assertEquals(PassResult.FUMBLE, evaluate(2, PassingDistance.SHORT_PASS, 1, true));
	}

	@Test
	void naturalOneIsFumbleRegardlessOfModifiers() {
		assertEquals(PassResult.FUMBLE, evaluate(1, PassingDistance.QUICK_PASS, 0, false));
		assertEquals(PassResult.FUMBLE, evaluate(1, PassingDistance.QUICK_PASS, 0, true));
		assertEquals(PassResult.FUMBLE, evaluate(1, PassingDistance.QUICK_PASS, -1, false));
	}

	@Test
	void naturalOneIsSavedFumbleWithSafePass() {
		when(thrower.hasSkillProperty(NamedProperties.dontDropFumbles)).thenReturn(true);

		assertEquals(PassResult.SAVED_FUMBLE, evaluate(1, PassingDistance.QUICK_PASS, 0, false));
	}

	@Test
	void statBasedModifierRaisingResultToOneIsInaccurate() {
		when(thrower.getPassingWithModifiers()).thenReturn(4);
		StatBasedRollModifier statBasedRollModifier = mock(StatBasedRollModifier.class);
		when(statBasedRollModifier.getModifier()).thenReturn(1);

		assertEquals(PassResult.INACCURATE, mechanic.evaluatePass(thrower, 3, PassingDistance.LONG_BOMB,
			Collections.emptyList(), false, statBasedRollModifier));
	}

	private PassResult evaluate(int roll, PassingDistance distance, int modifier, boolean bomb) {
		when(thrower.getPassingWithModifiers()).thenReturn(4);
		PassModifier passModifier = mock(PassModifier.class);
		when(passModifier.getModifier()).thenReturn(modifier);
		return mechanic.evaluatePass(thrower, roll, distance, Collections.singletonList(passModifier), bomb);
	}

	private Player<?> mockPlayer(String id, Team team) {
		Player<?> player = mock(Player.class);
		when(player.getId()).thenReturn(id);
		when(player.getTeam()).thenReturn(team);
		return player;
	}
}
