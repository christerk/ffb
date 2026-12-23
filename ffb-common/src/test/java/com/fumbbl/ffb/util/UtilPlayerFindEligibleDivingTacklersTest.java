package com.fumbbl.ffb.util;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UtilPlayerFindEligibleDivingTacklersTest {

	private static final FieldCoordinate FROM = new FieldCoordinate(5, 5);
	private static final FieldCoordinate TO = new FieldCoordinate(6, 5);

	private Game game;
	private FieldModel fieldModel;
	private Team awayTeam;
	private final List<FieldCoordinate> adjacentCoordinates = new ArrayList<>();

	@BeforeEach
	void setUp() {
		Team homeTeam = mock(Team.class);
		awayTeam = mock(Team.class);

		Player<?> dodger = mock(Player.class);
		when(dodger.getTeam()).then(invocation -> homeTeam);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		when(actingPlayer.getPlayer()).then(invocation -> dodger);

		fieldModel = mock(FieldModel.class);
		when(fieldModel.findAdjacentCoordinates(any(FieldCoordinate.class), any(FieldCoordinateBounds.class), anyInt(),
			anyBoolean())).then(invocation -> adjacentCoordinates.toArray(new FieldCoordinate[0]));

		GameOptions gameOptions = mock(GameOptions.class);
		when(gameOptions.getOptionWithDefault(any(GameOptionId.class)))
			.thenReturn(new GameOptionBoolean(GameOptionId.DIVING_TACKLE_LEAVING_TZ_ONLY).setValue(false));

		game = mock(Game.class);
		when(game.getActingPlayer()).then(invocation -> actingPlayer);
		when(game.getFieldModel()).then(invocation -> fieldModel);
		when(game.getTeamHome()).then(invocation -> homeTeam);
		when(game.getTeamAway()).then(invocation -> awayTeam);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
		when(game.getOptions()).thenReturn(gameOptions);
	}

	@Test
	void standingDivingTacklerIsEligible() {
		Player<?> tackler = placeDivingTackler("tackler", new FieldCoordinate(5, 6), standing());

		assertContainsExactly(new Player<?>[]{tackler}, findEligibleDivingTacklers());
	}

	@Test
	void chompedDivingTacklerIsNotEligible() {
		placeDivingTackler("chomped", new FieldCoordinate(5, 6), standing().changeChomped(true));

		assertContainsExactly(new Player<?>[0], findEligibleDivingTacklers());
	}

	@Test
	void rootedDivingTacklerIsNotEligible() {
		placeDivingTackler("rooted", new FieldCoordinate(5, 6), standing().changeRooted(true));

		assertContainsExactly(new Player<?>[0], findEligibleDivingTacklers());
	}

	@Test
	void onlyUnpinnedDivingTacklersAreEligible() {
		Player<?> tackler = placeDivingTackler("tackler", new FieldCoordinate(4, 6), standing());
		placeDivingTackler("chomped", new FieldCoordinate(5, 6), standing().changeChomped(true));
		placeDivingTackler("rooted", new FieldCoordinate(4, 4), standing().changeRooted(true));

		assertContainsExactly(new Player<?>[]{tackler}, findEligibleDivingTacklers());
	}

	private Player<?>[] findEligibleDivingTacklers() {
		return UtilPlayer.findEligibleDivingTacklers(game, FROM, TO, NamedProperties.canAttemptToTackleDodgingPlayer);
	}

	private PlayerState standing() {
		return new PlayerState(PlayerState.STANDING).changeActive(true);
	}

	private Player<?> placeDivingTackler(String id, FieldCoordinate coordinate, PlayerState playerState) {
		Player<?> tackler = mock(Player.class);
		when(tackler.getId()).thenReturn(id);
		when(tackler.getTeam()).then(invocation -> awayTeam);
		when(tackler.hasSkillProperty(NamedProperties.canAttemptToTackleDodgingPlayer)).thenReturn(true);
		when(fieldModel.getPlayer(coordinate)).then(invocation -> tackler);
		when(fieldModel.getPlayerState(tackler)).thenReturn(playerState);
		when(fieldModel.getPlayerCoordinate(tackler)).thenReturn(coordinate);
		adjacentCoordinates.add(coordinate);
		return tackler;
	}

	private void assertContainsExactly(Player<?>[] expected, Player<?>[] actual) {
		assertArrayEquals(ids(expected), ids(actual));
	}

	private String[] ids(Player<?>[] players) {
		return Arrays.stream(players).map(Player::getId).sorted().toArray(String[]::new);
	}
}
