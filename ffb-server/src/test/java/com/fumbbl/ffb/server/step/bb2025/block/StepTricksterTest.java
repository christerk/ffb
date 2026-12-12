package com.fumbbl.ffb.server.step.bb2025.block;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.NetCommand;
import com.fumbbl.ffb.net.commands.ClientCommandFieldCoordinate;
import com.fumbbl.ffb.net.commands.ClientCommandPickUpChoice;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.report.IReport;
import com.fumbbl.ffb.report.bb2025.ReportChompRemoved;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.util.ServerUtilBlock;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class StepTricksterTest {
	private static final PlayerState STANDING = new PlayerState(PlayerState.STANDING).changeActive(true);
	private static final PlayerState BLOCKED = new PlayerState(PlayerState.BLOCKED).changeActive(true);
	private static final FieldCoordinate ATTACKER_POSITION = new FieldCoordinate(10, 7);
	private static final FieldCoordinate DEFENDER_POSITION = new FieldCoordinate(11, 7);
	// still adjacent to the attacker
	private static final FieldCoordinate TRICKSTER_TARGET = new FieldCoordinate(10, 8);

	private final List<StepParameter> publishedParameters = new ArrayList<>();

	private Game game;
	private FieldModel fieldModel;
	private Player<?> attacker;
	private Player<?> defender;
	private Skill trickster;

	private MockedStatic<UtilServerDialog> utilServerDialog;
	private MockedStatic<UtilServerSteps> utilServerSteps;
	private MockedStatic<ServerUtilBlock> serverUtilBlock;
	private MockedStatic<UtilServerGame> utilServerGame;

	private StepTrickster step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		game = mock(Game.class);
		fieldModel = new FieldModel(game);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		StepStack stepStack = mock(StepStack.class);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		trickster = mock(Skill.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(stepStack);
		doAnswer(invocation -> publishedParameters.add(invocation.getArgument(0)))
			.when(stepStack).publishStepParameter(any());

		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getActingPlayer()).thenReturn(actingPlayer);

		attacker = place("attacker", ATTACKER_POSITION, STANDING);
		defender = place("defender", DEFENDER_POSITION, BLOCKED);
		doReturn(attacker).when(actingPlayer).getPlayer();
		doReturn(defender).when(game).getDefender();

		when(trickster.hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)).thenReturn(true);
		when(defender.hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)).thenReturn(true);
		doReturn(trickster).when(defender).getSkillWithProperty(NamedProperties.canMoveBeforeBeingBlocked);
		when(attacker.getSkillWithProperty(any())).thenReturn(null);

		utilServerDialog = mockStatic(UtilServerDialog.class);
		utilServerSteps = mockStatic(UtilServerSteps.class);
		serverUtilBlock = mockStatic(ServerUtilBlock.class);
		utilServerGame = mockStatic(UtilServerGame.class);
		utilServerSteps.when(() -> UtilServerSteps.checkCommandIsFromPassivePlayer(any(), any())).thenReturn(true);
		utilServerSteps.when(() -> UtilServerSteps.checkCommandIsFromCurrentPlayer(any(), any())).thenReturn(true);
		utilServerSteps.when(() -> UtilServerSteps.checkCommandIsFromAwayPlayer(any(), any())).thenReturn(false);

		step = new StepTrickster(gameState);
		// skips the skill cancelling check
		step.setParameter(new StepParameter(StepParameterKey.USING_CHOMP, true));
	}

	@AfterEach
	void tearDown() {
		utilServerDialog.close();
		utilServerSteps.close();
		serverUtilBlock.close();
		utilServerGame.close();
	}

	@Test
	void releasesChompOnDefenderEvenWhenStayingAdjacentToChomper() {
		fieldModel.addChomp(attacker, defender);
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING.changeChomped(true)));

		useTrickster();

		assertEquals(TRICKSTER_TARGET, fieldModel.getPlayerCoordinate(defender));
		assertFalse(fieldModel.getPlayerState(defender).isChomped());
		assertTrue(fieldModel.notChomped(attacker, defender));
		assertReleased("defender", true);
	}

	@Test
	void publishesOldDefenderStateWithoutChompSoItIsNotRestoredDuringBlockResolution() {
		fieldModel.addChomp(attacker, defender);
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING.changeChomped(true)));

		useTrickster();

		Optional<PlayerState> published = publishedOldDefenderState();
		assertTrue(published.isPresent());
		assertFalse(published.get().isChomped());
		assertEquals(PlayerState.STANDING, published.get().getBase());
	}

	@Test
	void keepsDefenderChompedWhileAnotherPlayerStillHoldsThem() {
		Player<?> otherChomper = place("otherChomper", new FieldCoordinate(12, 7), STANDING);
		fieldModel.addChomp(attacker, defender);
		fieldModel.addChomp(otherChomper, defender);
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING.changeChomped(true)));

		useTrickster();

		assertFalse(fieldModel.getPlayerState(defender).isChomped());
		assertTrue(fieldModel.notChomped(otherChomper, defender));
		assertReleased("defender", true);
	}

	@Test
	void releasesPlayersChompedByTheDefender() {
		fieldModel.addChomp(defender, attacker);
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING));

		useTrickster();

		assertFalse(fieldModel.getPlayerState(attacker).isChomped());
		assertTrue(fieldModel.notChomped(defender, attacker));
		assertReleased("attacker", true);
		assertFalse(publishedOldDefenderState().isPresent());
	}

	@Test
	void doesNotTouchOldDefenderStateWithoutChomps() {
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING));

		useTrickster();

		assertEquals(TRICKSTER_TARGET, fieldModel.getPlayerCoordinate(defender));
		assertFalse(publishedOldDefenderState().isPresent());
		assertEquals(0, chompRemovedReports().size());
	}

	private void useTrickster() {
		step.start();
		step.handleCommand(command(new ClientCommandUseSkill(trickster, true, defender.getId(), null, false)));
		step.handleCommand(command(new ClientCommandFieldCoordinate(TRICKSTER_TARGET)));
		// animation finished, step is executed again
		step.handleCommand(command(new ClientCommandPickUpChoice(false)));
	}

	private ReceivedCommand command(NetCommand netCommand) {
		return new ReceivedCommand(netCommand, null);
	}

	private Player<?> place(String id, FieldCoordinate coordinate, PlayerState state) {
		Player<?> player = mock(Player.class);
		when(player.getId()).thenReturn(id);
		when(game.getPlayerById(id)).thenAnswer(invocation -> player);
		fieldModel.setPlayerCoordinate(player, coordinate);
		fieldModel.setPlayerState(player, state);
		return player;
	}

	private Optional<PlayerState> publishedOldDefenderState() {
		return publishedParameters.stream()
			.filter(parameter -> parameter.getKey() == StepParameterKey.OLD_DEFENDER_STATE)
			.map(parameter -> (PlayerState) parameter.getValue())
			.reduce((first, second) -> second);
	}

	private List<ReportChompRemoved> chompRemovedReports() {
		List<ReportChompRemoved> reports = new ArrayList<>();
		for (IReport report : step.getResult().getReportList().getReports()) {
			if (report instanceof ReportChompRemoved) {
				reports.add((ReportChompRemoved) report);
			}
		}
		return reports;
	}

	private void assertReleased(String playerId, boolean free) {
		List<ReportChompRemoved> reports = chompRemovedReports();
		assertTrue(reports.stream().anyMatch(report -> report.getPlayer().equals(playerId) && report.isSuccessful() == free),
			() -> "No chomp removed report for " + playerId + " in " + Arrays.toString(reports.stream().map(ReportChompRemoved::getPlayer).toArray()));
	}
}
