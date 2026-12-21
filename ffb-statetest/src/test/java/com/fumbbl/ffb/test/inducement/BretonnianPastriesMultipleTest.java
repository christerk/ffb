package com.fumbbl.ffb.test.inducement;

import com.eclipsesource.json.Json;
import com.eclipsesource.json.JsonObject;
import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.ApothecaryStatus;
import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.dialog.DialogUseApothecariesParameter;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.mixed.InjuryDescription;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.InducementSet;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.net.commands.ClientCommandUseApothecaries;
import com.fumbbl.ffb.net.commands.ClientCommandUseApothecary;
import com.fumbbl.ffb.net.commands.ClientCommandUseInducement;
import com.fumbbl.ffb.net.commands.ServerCommandModelSync;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.bb2025.mutliblock.StepApothecaryMultiple;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BretonnianPastriesMultipleTest {

	private TestServer testServer;
	private GameState state;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
		state = new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, t -> t
				.player("home1", p -> p.at(7, 7).stats(6, 3, 3, 5, 8))
				.player("home2", p -> p.at(7, 8).stats(6, 3, 3, 5, 8)))
			.withTeam(false, t -> t
				.player("away1", p -> p.at(8, 7).stats(6, 3, 3, 5, 8))
				.player("away2", p -> p.at(8, 8).stats(6, 3, 3, 5, 8)))
			.build();
		state.getGame().setHomePlaying(true);
		addPastries(state.getGame().getTurnDataHome().getInducementSet());
		addPastries(state.getGame().getTurnDataAway().getInducementSet());
	}

	@Test
	public void pastriesAreOfferedForAllKnockedOutPlayersInOneDialog() {
		StepApothecaryMultiple step = defenderStep(knockedOut("away1"), knockedOut("away2"));
		step.start();

		DialogUseApothecariesParameter parameter = pastriesDialog();
		assertEquals("awayTeam", parameter.getTeamId());
		assertEquals(Arrays.asList("away1", "away2"), pastriesOfferedFor());
		assertTrue(parameter.getInjuryDescriptions().stream()
			.allMatch(description -> description.getApothecaryTypes().isEmpty()
				&& pastries().getName().equals(description.getKnockoutReserveInducement().getName())));
	}

	@Test
	public void successfulRollMovesOnlyTheChosenPlayerToReserves() {
		StepApothecaryMultiple step = defenderStep(knockedOut("away1"), knockedOut("away2"));
		step.start();

		TestRolls.on(state).general(3);
		accept(step, "away1");

		assertEquals(Arrays.asList("used:awayTeam:1", "roll:away1:3"), pastriesReports());
		assertEquals(PlayerState.RESERVE, playerState("away1"));
		assertEquals(PlayerState.KNOCKED_OUT, playerState("away2"));
		assertFalse(awayInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void decliningTheDialogOffersNoFurtherPastries() {
		StepApothecaryMultiple step = defenderStep(knockedOut("away1"), knockedOut("away2"));
		step.start();

		decline(step);

		assertNoPastriesOffered();
		assertTrue(pastriesReports().isEmpty());
		assertEquals(PlayerState.KNOCKED_OUT, playerState("away1"));
		assertEquals(PlayerState.KNOCKED_OUT, playerState("away2"));
		assertTrue(awayInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void failedRollOffersThePastriesAgainForAllKnockedOutPlayersWhileUsesRemain() {
		addPastries(awayInducements());
		StepApothecaryMultiple step = defenderStep(knockedOut("away1"), knockedOut("away2"));
		step.start();

		TestRolls.on(state).general(1);
		accept(step, "away1");

		assertEquals(Arrays.asList("away1", "away2"), pastriesOfferedFor());

		TestRolls.on(state).general(4);
		accept(step, "away2");

		assertEquals(Arrays.asList("used:awayTeam:1", "roll:away1:1", "used:awayTeam:1", "roll:away2:4"),
			pastriesReports());
		assertEquals(PlayerState.KNOCKED_OUT, playerState("away1"));
		assertInReserves("away2");
		assertFalse(awayInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void turnTimerIsStoppedWhileTheOpponentDecides() {
		Game game = state.getGame();
		game.setStarted(new Date());
		state.setTurnTimeStarted(System.currentTimeMillis() - 1000);

		StepApothecaryMultiple step = defenderStep(knockedOut("away1"), knockedOut("away2"));
		step.start();

		pastriesDialog();
		assertTrue(game.isWaitingForOpponent());
		assertEquals(0, state.getTurnTimeStarted());

		TestRolls.on(state).general(4);
		accept(step, "away1");

		assertFalse(game.isWaitingForOpponent());
		assertNotEquals(0, state.getTurnTimeStarted());
	}

	@Test
	public void attackerKnockedOutTwiceIsPlacedInReservesAfterSuccessfulPastries() {
		falling("home1");
		StepApothecaryMultiple step = attackerStep(knockedOut("home1"), knockedOut("home1"));
		step.start();

		TestRolls.on(state).general(6);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:6"), pastriesReports());
		assertInReserves("home1");
		assertFalse(homeInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void attackerKnockedOutAndStunnedIsPlacedInReservesAfterSuccessfulPastries() {
		falling("home1");
		StepApothecaryMultiple step = attackerStep(knockedOut("home1"), stunned("home1"));
		step.start();

		TestRolls.on(state).general(2);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:2"), pastriesReports());
		assertInReserves("home1");
		assertFalse(homeInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void attackerStunnedAndKnockedOutIsPlacedInReservesAfterSuccessfulPastries() {
		falling("home1");
		StepApothecaryMultiple step = attackerStep(stunned("home1"), knockedOut("home1"));
		step.start();

		TestRolls.on(state).general(5);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:5"), pastriesReports());
		assertInReserves("home1");
	}

	@Test
	public void attackerKnockedOutTwiceStaysKnockedOutAfterFailedPastries() {
		falling("home1");
		StepApothecaryMultiple step = attackerStep(knockedOut("home1"), knockedOut("home1"));
		step.start();

		TestRolls.on(state).general(1);
		accept(step, "home1");

		assertNoPastriesOffered();
		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:1"), pastriesReports());
		assertEquals(PlayerState.KNOCKED_OUT, playerState("home1"));
	}

	@Test
	public void attackerKnockedOutTwiceIsOfferedPastriesOnlyOnceWhenDeclined() {
		addPastries(homeInducements());
		falling("home1");
		StepApothecaryMultiple step = attackerStep(knockedOut("home1"), knockedOut("home1"));
		step.start();

		assertEquals(Collections.singletonList("home1"), pastriesOfferedFor());
		decline(step);

		assertNoPastriesOffered();
		assertTrue(pastriesReports().isEmpty());
		assertEquals(PlayerState.KNOCKED_OUT, playerState("home1"));
		assertEquals(0, homeInducements().get(pastries()).getUses());
	}

	@Test
	public void attackerKnockedOutTwiceIsOfferedPastriesAgainWhenTheRollFails() {
		addPastries(homeInducements());
		falling("home1");
		StepApothecaryMultiple step = attackerStep(knockedOut("home1"), knockedOut("home1"));
		step.start();

		TestRolls.on(state).general(1);
		accept(step, "home1");

		assertEquals(Collections.singletonList("home1"), pastriesOfferedFor());

		TestRolls.on(state).general(4);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:1", "used:homeTeam:1", "roll:home1:4"),
			pastriesReports());
		assertInReserves("home1");
		assertFalse(homeInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void failedRollOffersTheApothecaryAgain() {
		state.getGame().getTurnDataAway().setApothecaries(1);
		StepApothecaryMultiple step = defenderStep(requestApothecary(knockedOut("away1")));
		step.start();

		assertEquals(Collections.singletonList("away1"), pastriesOfferedFor());
		TestRolls.on(state).general(1);
		accept(step, "away1");

		List<InjuryDescription> descriptions = pastriesDialog().getInjuryDescriptions();
		assertEquals(1, descriptions.size());
		assertEquals("away1", descriptions.get(0).getPlayerId());
		assertFalse(descriptions.get(0).getApothecaryTypes().isEmpty());
		assertNoPastriesOffered();

		useApothecary(step, "away1");

		assertEquals(PlayerState.STUNNED, playerState("away1"));
		assertEquals(0, state.getGame().getTurnDataAway().getApothecaries());
		assertEquals(Arrays.asList("used:awayTeam:1", "roll:away1:1"), pastriesReports());
	}

	@Test
	public void pastriesAreNotOfferedWhenACasualtyFollowsTheKnockOut() {
		falling("home1");
		StepApothecaryMultiple step = attackerStep(knockedOut("home1"), badlyHurt("home1"));
		step.start();

		assertCasualtyWithoutPastries();
	}

	@Test
	public void pastriesAreNotOfferedWhenACasualtyPrecedesTheKnockOut() {
		falling("home1");
		StepApothecaryMultiple step = attackerStep(badlyHurt("home1"), knockedOut("home1"));
		step.start();

		assertCasualtyWithoutPastries();
	}

	@Test
	public void pastriesAreNotOfferedForAPlayerTheApothecaryTreated() {
		state.getGame().getTurnDataHome().setApothecaries(1);
		falling("home1");
		StepApothecaryMultiple step = attackerStep(requestApothecary(knockedOut("home1")),
			requestApothecary(knockedOut("home1")));
		step.start();

		useApothecary(step, "home1");

		assertNoPastriesOffered();
		assertTrue(pastriesReports().isEmpty());
		assertEquals(0, homeInducements().getInducementMapping().get(pastries()).getUses());
	}

	@Test
	public void pastriesAreOfferedForAnotherPlayerThanTheOneTheApothecaryTreated() {
		state.getGame().getTurnDataAway().setApothecaries(1);
		StepApothecaryMultiple step = defenderStep(requestApothecary(knockedOut("away1")),
			requestApothecary(knockedOut("away2")));
		step.start();

		assertEquals(Arrays.asList("away1", "away2"), pastriesOfferedFor());
		useApothecary(step, "away1");

		assertEquals(Collections.singletonList("away2"), pastriesOfferedFor());
		assertTrue(pastriesDialog().getInjuryDescriptions().get(0).getApothecaryTypes().isEmpty());
	}

	@Test
	public void defenderReloadedWhileThePastriesDialogIsOpenGoesToReserves() {
		StepApothecaryMultiple step = reload(defenderStep(knockedOut("away1"), knockedOut("away2")));

		TestRolls.on(state).general(3);
		accept(step, "away1");

		assertEquals(Arrays.asList("used:awayTeam:1", "roll:away1:3"), pastriesReports());
		assertInReserves("away1");
		assertEquals(PlayerState.KNOCKED_OUT, playerState("away2"));
		assertFalse(awayInducements().hasUsesLeft(pastries()));
	}

	@Test
	public void attackerKnockedOutTwiceReloadedWhileThePastriesDialogIsOpenGoesToReserves() {
		falling("home1");
		StepApothecaryMultiple step = reload(attackerStep(knockedOut("home1"), knockedOut("home1")));

		TestRolls.on(state).general(6);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:6"), pastriesReports());
		assertInReserves("home1");
	}

	@Test
	public void attackerKnockedOutAndStunnedReloadedWhileThePastriesDialogIsOpenGoesToReserves() {
		falling("home1");
		StepApothecaryMultiple step = reload(attackerStep(knockedOut("home1"), stunned("home1")));

		TestRolls.on(state).general(4);
		accept(step, "home1");

		assertInReserves("home1");
	}

	@Test
	public void reloadedHomeOfferUsesHomePastriesWhenAwayHasNoneLeft() {
		Inducement awayPastries = new Inducement(pastries(), 1);
		awayPastries.setUses(1);
		awayInducements().addInducement(awayPastries);
		falling("home1");
		StepApothecaryMultiple step = reload(attackerStep(knockedOut("home1")));

		TestRolls.on(state).general(5);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:5"), pastriesReports());
		assertInReserves("home1");
		assertFalse(homeInducements().hasUsesLeft(pastries()));
		assertEquals(1, awayInducements().getInducementMapping().get(pastries()).getUses());
	}

	@Test
	public void reloadedHomeOfferUsesHomePastriesWhenAwayHasOneLeft() {
		falling("home1");
		StepApothecaryMultiple step = reload(attackerStep(knockedOut("home1")));

		TestRolls.on(state).general(5);
		accept(step, "home1");

		assertEquals(Arrays.asList("used:homeTeam:1", "roll:home1:5"), pastriesReports());
		assertInReserves("home1");
		assertFalse(homeInducements().hasUsesLeft(pastries()));
		assertTrue(awayInducements().hasUsesLeft(pastries()));
	}

	private void assertCasualtyWithoutPastries() {
		Game game = state.getGame();
		assertNoPastriesOffered();
		assertEquals(PlayerState.BADLY_HURT, playerState("home1"));
		assertEquals(FieldCoordinate.BH_HOME_X, game.getFieldModel().getPlayerCoordinate(game.getPlayerById("home1")).getX());
		assertTrue(pastriesReports().isEmpty());
		assertEquals(0, homeInducements().getInducementMapping().get(pastries()).getUses());
	}

	private StepApothecaryMultiple reload(StepApothecaryMultiple step) {
		step.start();
		assertEquals(DialogId.USE_APOTHECARIES, dialogId());
		JsonObject saved = step.toJsonValue();
		StepApothecaryMultiple restored = new StepApothecaryMultiple(state)
			.initFrom(state.getGame().getRules(), Json.parse(saved.toString()));
		assertEquals(saved, restored.toJsonValue());
		return restored;
	}

	private void useApothecary(IStep step, String playerId) {
		step.handleCommand(new ReceivedCommand(new ClientCommandUseApothecary(playerId, true, ApothecaryType.TEAM, null,
			new PlayerState(PlayerState.KNOCKED_OUT)), null));
	}

	private InjuryResult requestApothecary(InjuryResult injuryResult) {
		injuryResult.injuryContext().setApothecaryStatus(ApothecaryStatus.DO_REQUEST);
		return injuryResult;
	}

	private StepApothecaryMultiple defenderStep(InjuryResult... injuryResults) {
		return step(false, injuryResults);
	}

	private StepApothecaryMultiple attackerStep(InjuryResult... injuryResults) {
		return step(true, injuryResults);
	}

	private StepApothecaryMultiple step(boolean actingTeam, InjuryResult... injuryResults) {
		StepApothecaryMultiple step = new StepApothecaryMultiple(state);
		StepParameterSet parameters = new StepParameterSet();
		parameters.add(new StepParameter(StepParameterKey.ACTING_TEAM, actingTeam));
		step.init(parameters);
		for (InjuryResult injuryResult : injuryResults) {
			assertTrue(step.setParameter(StepParameter.from(StepParameterKey.INJURY_RESULT, injuryResult)));
		}
		return step;
	}

	private void accept(IStep step, String playerId) {
		step.handleCommand(new ReceivedCommand(new ClientCommandUseInducement(pastries(), new String[]{playerId}), null));
	}

	private void decline(IStep step) {
		step.handleCommand(new ReceivedCommand(new ClientCommandUseApothecaries(Collections.emptyList()), null));
	}

	private DialogUseApothecariesParameter pastriesDialog() {
		IDialogParameter dialogParameter = state.getGame().getDialogParameter();
		assertEquals(DialogId.USE_APOTHECARIES, dialogParameter.getId());
		return (DialogUseApothecariesParameter) dialogParameter;
	}

	private List<String> pastriesOfferedFor() {
		return pastriesDialog().getInjuryDescriptions().stream()
			.filter(description -> description.getKnockoutReserveInducement() != null)
			.map(InjuryDescription::getPlayerId)
			.collect(Collectors.toList());
	}

	private void assertNoPastriesOffered() {
		IDialogParameter dialogParameter = state.getGame().getDialogParameter();
		assertFalse((dialogParameter instanceof DialogUseApothecariesParameter)
				&& ((DialogUseApothecariesParameter) dialogParameter).getInjuryDescriptions().stream()
				.anyMatch(description -> description.getKnockoutReserveInducement() != null),
			"Expected no pastries offer, was " + dialogParameter);
	}

	private InjuryResult knockedOut(String playerId) {
		return injury(playerId, PlayerState.KNOCKED_OUT);
	}

	private InjuryResult stunned(String playerId) {
		return injury(playerId, PlayerState.STUNNED);
	}

	private InjuryResult badlyHurt(String playerId) {
		return injury(playerId, PlayerState.BADLY_HURT);
	}

	private InjuryResult injury(String playerId, int base) {
		Game game = state.getGame();
		String attackerId = playerId.startsWith("home") ? "away1" : "home1";
		InjuryResult injuryResult = new InjuryResult();
		injuryResult.injuryContext().setInjuryType(new Block());
		injuryResult.injuryContext().setDefenderId(playerId);
		injuryResult.injuryContext().setAttackerId(attackerId);
		injuryResult.injuryContext()
			.setDefenderCoordinate(game.getFieldModel().getPlayerCoordinate(game.getPlayerById(playerId)));
		injuryResult.injuryContext().setApothecaryMode(ApothecaryMode.DEFENDER);
		injuryResult.injuryContext().setArmorBroken(true);
		injuryResult.injuryContext().setInjury(new PlayerState(base));
		injuryResult.injuryContext().setSufferedInjury(new PlayerState(base));
		injuryResult.injuryContext().setApothecaryStatus(ApothecaryStatus.NO_APOTHECARY);
		return injuryResult;
	}

	private void addPastries(InducementSet inducementSet) {
		Inducement inducement = inducementSet.getInducementMapping().get(pastries());
		inducementSet.addInducement(new Inducement(pastries(), inducement == null ? 1 : inducement.getValue() + 1));
	}

	private void falling(String playerId) {
		Game game = state.getGame();
		Player<?> player = game.getPlayerById(playerId);
		game.getFieldModel().setPlayerState(player, game.getFieldModel().getPlayerState(player).changeBase(PlayerState.FALLING));
	}

	private void assertInReserves(String playerId) {
		Game game = state.getGame();
		Player<?> player = game.getPlayerById(playerId);
		assertEquals(PlayerState.RESERVE, playerState(playerId));
		int reservesBox = game.getTeamHome().hasPlayer(player) ? FieldCoordinate.RSV_HOME_X : FieldCoordinate.RSV_AWAY_X;
		assertEquals(reservesBox, game.getFieldModel().getPlayerCoordinate(player).getX());
	}

	private DialogId dialogId() {
		IDialogParameter dialogParameter = state.getGame().getDialogParameter();
		return dialogParameter == null ? null : dialogParameter.getId();
	}

	private int playerState(String playerId) {
		Game game = state.getGame();
		return game.getFieldModel().getPlayerState(game.getPlayerById(playerId)).getBase();
	}

	private InducementSet homeInducements() {
		return state.getGame().getTurnDataHome().getInducementSet();
	}

	private InducementSet awayInducements() {
		return state.getGame().getTurnDataAway().getInducementSet();
	}

	private List<String> pastriesReports() {
		return Arrays.stream(state.getGameLog().getServerCommands())
			.filter(command -> command instanceof ServerCommandModelSync)
			.flatMap(command -> Arrays.stream(((ServerCommandModelSync) command).getReportList().getReports()))
			.map(report -> BretonnianPastriesTest.describe(report, pastries()))
			.filter(Objects::nonNull)
			.collect(Collectors.toList());
	}

	private InducementType pastries() {
		InducementTypeFactory factory = state.getGame().getFactory(FactoryType.Factory.INDUCEMENT_TYPE);
		return factory.forName("bretonnianPastries");
	}
}
