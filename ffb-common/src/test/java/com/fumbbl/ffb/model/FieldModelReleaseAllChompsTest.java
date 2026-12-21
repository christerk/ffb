package com.fumbbl.ffb.model;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FieldModelReleaseAllChompsTest {

	private Game game;
	private FieldModel fieldModel;

	@BeforeEach
	void setUp() {
		game = mock(Game.class);
		fieldModel = new FieldModel(game);
		when(game.getFieldModel()).thenReturn(fieldModel);
	}

	@Test
	void releasesPlayersChompedByThePlayer() {
		Player<?> player = place("player", new FieldCoordinate(10, 7));
		Player<?> chompee = place("chompee", new FieldCoordinate(11, 7));
		fieldModel.addChomp(player, chompee);

		Map<String, Boolean> result = fieldModel.releaseAllChomps(player);

		assertEquals(1, result.size());
		assertTrue(result.get("chompee"));
		assertFalse(fieldModel.getPlayerState(chompee).isChomped());
		assertTrue(fieldModel.notChomped(player, chompee));
	}

	@Test
	void releasesThePlayerFromAllChompers() {
		Player<?> player = place("player", new FieldCoordinate(10, 7));
		Player<?> chomper = place("chomper", new FieldCoordinate(11, 7));
		Player<?> otherChomper = place("otherChomper", new FieldCoordinate(9, 7));
		fieldModel.addChomp(chomper, player);
		fieldModel.addChomp(otherChomper, player);

		Map<String, Boolean> result = fieldModel.releaseAllChomps(player);

		assertEquals(1, result.size());
		assertTrue(result.get("player"));
		assertFalse(fieldModel.getPlayerState(player).isChomped());
		assertTrue(fieldModel.notChomped(chomper, player));
		assertTrue(fieldModel.notChomped(otherChomper, player));
	}

	@Test
	void keepsChompeeHeldByAnotherChomper() {
		Player<?> player = place("player", new FieldCoordinate(10, 7));
		Player<?> otherChomper = place("otherChomper", new FieldCoordinate(12, 7));
		Player<?> chompee = place("chompee", new FieldCoordinate(11, 7));
		fieldModel.addChomp(player, chompee);
		fieldModel.addChomp(otherChomper, chompee);

		Map<String, Boolean> result = fieldModel.releaseAllChomps(player);

		assertFalse(result.get("chompee"));
		assertTrue(fieldModel.getPlayerState(chompee).isChomped());
		assertFalse(fieldModel.notChomped(otherChomper, chompee));
	}

	@Test
	void releasesBothDirectionsAndLeavesUnrelatedChompsAlone() {
		Player<?> player = place("player", new FieldCoordinate(10, 7));
		Player<?> chomper = place("chomper", new FieldCoordinate(9, 7));
		Player<?> chompee = place("chompee", new FieldCoordinate(11, 7));
		Player<?> unrelatedChomper = place("unrelatedChomper", new FieldCoordinate(20, 7));
		Player<?> unrelatedChompee = place("unrelatedChompee", new FieldCoordinate(21, 7));
		fieldModel.addChomp(chomper, player);
		fieldModel.addChomp(player, chompee);
		fieldModel.addChomp(unrelatedChomper, unrelatedChompee);

		Map<String, Boolean> result = fieldModel.releaseAllChomps(player);

		assertEquals(2, result.size());
		assertTrue(result.get("player"));
		assertTrue(result.get("chompee"));
		assertFalse(fieldModel.getPlayerState(player).isChomped());
		assertFalse(fieldModel.getPlayerState(chompee).isChomped());
		assertTrue(fieldModel.getPlayerState(unrelatedChompee).isChomped());
	}

	@Test
	void returnsEmptyResultWithoutChomps() {
		Player<?> player = place("player", new FieldCoordinate(10, 7));

		assertTrue(fieldModel.releaseAllChomps(player).isEmpty());
	}

	private Player<?> place(String id, FieldCoordinate coordinate) {
		Player<?> player = mock(Player.class);
		when(player.getId()).thenReturn(id);
		when(game.getPlayerById(id)).thenAnswer(invocation -> player);
		fieldModel.setPlayerCoordinate(player, coordinate);
		fieldModel.setPlayerState(player, new PlayerState(PlayerState.STANDING).changeActive(true));
		return player;
	}
}
