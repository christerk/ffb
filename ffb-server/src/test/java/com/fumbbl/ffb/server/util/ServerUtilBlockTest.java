package com.fumbbl.ffb.server.util;

import com.fumbbl.ffb.DiceDecoration;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.factory.MechanicsFactory;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.mechanic.RollMechanic;
import com.fumbbl.ffb.skill.bb2025.SquigRage;
import com.fumbbl.ffb.util.UtilPlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServerUtilBlockTest {

	private static final FieldCoordinate ATTACKER_COORDINATE = new FieldCoordinate(10, 7);
	private static final FieldCoordinate OPPONENT_COORDINATE = new FieldCoordinate(11, 7);
	private static final FieldCoordinate TEAM_MATE_COORDINATE = new FieldCoordinate(9, 7);

	private final SquigRage squigRage = new SquigRage();

	private GameState gameState;
	private FieldModel fieldModel;
	private ActingPlayer actingPlayer;
	private MockedStatic<UtilPlayer> utilPlayer;
	private MockedStatic<ServerUtilPlayer> serverUtilPlayer;

	@BeforeEach
	void setUp() {
		squigRage.postConstruct();
		gameState = mock(GameState.class);
		Game game = mock(Game.class);
		fieldModel = mock(FieldModel.class);
		Team team = mock(Team.class);
		Team otherTeam = mock(Team.class);
		Player<?> ballAndChain = mock(Player.class);
		Player<?> opponent = mock(Player.class);
		Player<?> teamMate = mock(Player.class);

		when(gameState.getGame()).thenReturn(game);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
		when(game.getPlayerById("ballAndChain")).thenAnswer(invocation -> ballAndChain);
		when(ballAndChain.getId()).thenReturn("ballAndChain");
		when(opponent.getId()).thenReturn("opponent");
		when(teamMate.getId()).thenReturn("teamMate");
		doReturn(team).when(ballAndChain).getTeam();
		doReturn(otherTeam).when(opponent).getTeam();
		doReturn(team).when(teamMate).getTeam();
		when(ballAndChain.hasSkillProperty(NamedProperties.canBlockSameTeamPlayer)).thenReturn(true);
		when(ballAndChain.hasSkillProperty(NamedProperties.blocksDuringMove)).thenReturn(true);
		when(ballAndChain.getSkillWithProperty(NamedProperties.requiresRageRollBeforeDeclaringAction))
			.thenReturn(squigRage);
		when(fieldModel.getPlayerCoordinate(ballAndChain)).thenReturn(ATTACKER_COORDINATE);
		when(fieldModel.getPlayerCoordinate(opponent)).thenReturn(OPPONENT_COORDINATE);
		when(fieldModel.getPlayerCoordinate(teamMate)).thenReturn(TEAM_MATE_COORDINATE);

		MechanicsFactory mechanicsFactory = mock(MechanicsFactory.class);
		RollMechanic rollMechanic = mock(RollMechanic.class);
		doReturn(mechanicsFactory).when(game).getFactory(FactoryType.Factory.MECHANIC);
		when(mechanicsFactory.forName(Mechanic.Type.ROLL.name())).thenReturn(rollMechanic);

		actingPlayer = new ActingPlayer(game);
		actingPlayer.setPlayerId("ballAndChain");
		when(game.getActingPlayer()).thenReturn(actingPlayer);

		utilPlayer = mockStatic(UtilPlayer.class);
		utilPlayer.when(() -> UtilPlayer.findOtherTeam(game, ballAndChain)).thenReturn(otherTeam);
		utilPlayer.when(() -> UtilPlayer.findAdjacentBlockablePlayers(game, otherTeam, ATTACKER_COORDINATE))
			.thenReturn(new Player<?>[]{opponent});
		utilPlayer.when(() -> UtilPlayer.findAdjacentBlockablePlayers(game, team, ATTACKER_COORDINATE))
			.thenReturn(new Player<?>[]{teamMate});
		serverUtilPlayer = mockStatic(ServerUtilPlayer.class);
		serverUtilPlayer.when(() -> ServerUtilPlayer.findBlockStrength(any(), any(), anyInt(), any(), anyBoolean()))
			.thenReturn(3);
	}

	@AfterEach
	void tearDown() {
		utilPlayer.close();
		serverUtilPlayer.close();
	}

	@Test
	void blockForcedBySquigRageDecoratesOnlyOpponents() {
		actingPlayer.setPlayerAction(PlayerAction.BLOCK);
		actingPlayer.setMustCompleteAction(true);
		actingPlayer.markSkillUsed(squigRage);

		ServerUtilBlock.updateDiceDecorations(gameState);

		assertEquals(Collections.singletonList(OPPONENT_COORDINATE), decoratedCoordinates());
	}

	@Test
	void moveDecoratesTeamMatesForPlayersThatCanBlockThem() {
		actingPlayer.setPlayerAction(PlayerAction.MOVE);

		ServerUtilBlock.updateDiceDecorations(gameState);

		List<FieldCoordinate> coordinates = decoratedCoordinates();
		assertEquals(2, coordinates.size());
		assertEquals(OPPONENT_COORDINATE, coordinates.get(0));
		assertEquals(TEAM_MATE_COORDINATE, coordinates.get(1));
	}

	private List<FieldCoordinate> decoratedCoordinates() {
		ArgumentCaptor<DiceDecoration> captor = ArgumentCaptor.forClass(DiceDecoration.class);
		verify(fieldModel, atLeastOnce()).add(captor.capture());
		return captor.getAllValues().stream().map(DiceDecoration::getCoordinate).collect(Collectors.toList());
	}
}
