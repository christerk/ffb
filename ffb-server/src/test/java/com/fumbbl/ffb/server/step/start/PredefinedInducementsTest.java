package com.fumbbl.ffb.server.step.start;

import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.factory.GameOptionFactory;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Roster;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.TeamResult;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.IGameOption;
import com.fumbbl.ffb.report.IReport;
import com.fumbbl.ffb.report.bb2016.ReportInducementsBought;
import com.fumbbl.ffb.report.bb2020.ReportCardsAndInducementsBought;
import com.fumbbl.ffb.report.bb2025.ReportPrayersAndInducementsBought;
import com.fumbbl.ffb.server.DbUpdater;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.ServerMode;
import com.fumbbl.ffb.server.net.ServerCommunication;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.xml.IXmlReadable;
import com.fumbbl.ffb.xml.XmlHandler;
import org.junit.jupiter.api.Test;
import org.xml.sax.InputSource;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/**
 * Runs the inducement steps of the start game sequence with inducements that are predefined in the team xml.
 */
class PredefinedInducementsTest {

	private static final int TV = 1000000;
	private static final int WIZARD_COST = 150000;
	private static final int STAR_COST = 110000;
	private static final int PRAYER_COST = 50000;

	private static final String STAR_ID = "star";
	private static final String STAR_NAME = "Helmut Wulf";
	private static final String WIZARD = "<inducement type=\"wizard\" value=\"1\" uses=\"0\"/>";
	private static final String STAR = "<starPlayerSet><starPlayer positionId=\"" + STAR_ID + "\"/></starPlayerSet>";
	private static final String NO_SET = "";

	private GameState gameState;
	private Game game;

	@Test
	void bb2016AddsPredefinedSetsOnceWithoutAskingTheCoaches() throws Exception {
		setUpGame(Rules.BB2016, inducementSet(WIZARD + STAR), inducementSet(WIZARD), TV, TV + 100000);

		IStep step = buyBb2016(100000);

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertNull(game.getDialogParameter());
		assertEquals(1, game.getTeamHome().getPlayers().length);
		assertEquals(1, game.getTurnDataHome().getInducementSet().value(Usage.STAR));
		assertEquals(1, game.getTurnDataHome().getInducementSet().value(Usage.SPELL));
		assertEquals(1, game.getTurnDataAway().getInducementSet().value(Usage.SPELL));
		assertEquals(2, reports(step, ReportInducementsBought.class).size());
	}

	@Test
	void bb2016DoesNotAskTeamsWithoutPredefinedSet() throws Exception {
		setUpGame(Rules.BB2016, NO_SET, NO_SET, TV, TV + 100000);

		IStep step = buyBb2016(100000);

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertNull(game.getDialogParameter());
		assertEquals(0, game.getTurnDataHome().getInducementSet().getInducements().length);
	}

	@Test
	void bb2016RemovesStarHiredByBothTeams() throws Exception {
		setUpGame(Rules.BB2016, inducementSet(STAR), inducementSet(STAR), TV, TV);

		buyBb2016(0);

		assertStarOnNeitherTeam();
	}

	@Test
	void bb2020AddsPredefinedSetAndItsCost() throws Exception {
		setUpGame(Rules.BB2020, inducementSet(WIZARD + STAR), NO_SET, TV, TV);

		IStep step = buy(StepId.BUY_CARDS_AND_INDUCEMENTS);

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertStarOnHomeTeam();

		List<ReportCardsAndInducementsBought> reports = reports(step, ReportCardsAndInducementsBought.class);
		assertEquals(2, reports.size());
		assertEquals(WIZARD_COST + STAR_COST, reports.get(0).getGold());
		assertEquals(TV + WIZARD_COST + STAR_COST, reports.get(0).getNewTv());
		assertEquals(TV, reports.get(1).getNewTv());
	}

	@Test
	void bb2020ChargesUnderdogPettyCash() throws Exception {
		setUpGame(Rules.BB2020, NO_SET, inducementSet(WIZARD), TV + 200000, TV);

		buy(StepId.BUY_CARDS_AND_INDUCEMENTS);

		assertEquals(WIZARD_COST, away().getPettyCashUsed());
		assertEquals(0, away().getTreasurySpentOnInducements());
	}

	@Test
	void bb2020RemovesStarHiredByBothTeams() throws Exception {
		setUpGame(Rules.BB2020, inducementSet(STAR), inducementSet(STAR), TV, TV);

		buy(StepId.BUY_CARDS_AND_INDUCEMENTS);

		assertStarOnNeitherTeam();
	}

	@Test
	void bb2025IncludesStarsInCostAndTeamValue() throws Exception {
		setUpGame(Rules.BB2025, inducementSet(WIZARD + STAR), NO_SET, TV, TV + 200000);

		IStep step = buy(StepId.BUY_INDUCEMENTS);

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertStarOnHomeTeam();
		assertEquals(WIZARD_COST + STAR_COST, home().getPettyCashUsed());

		List<ReportPrayersAndInducementsBought> reports = reports(step, ReportPrayersAndInducementsBought.class);
		assertEquals(2, reports.size());
		assertEquals(WIZARD_COST + STAR_COST, reports.get(0).getGold());
		assertEquals(TV + WIZARD_COST + STAR_COST, reports.get(0).getNewTv());
		assertEquals(TV + 200000, reports.get(1).getNewTv());
	}

	@Test
	void bb2020DoesNotChargeTreasury() throws Exception {
		assertTreasuryIsNotCharged(Rules.BB2020, StepId.BUY_CARDS_AND_INDUCEMENTS);
	}

	@Test
	void bb2025DoesNotChargeTreasury() throws Exception {
		assertTreasuryIsNotCharged(Rules.BB2025, StepId.BUY_INDUCEMENTS);
	}

	@Test
	void bb2025RollsPredefinedPrayers() throws Exception {
		setUpGame(Rules.BB2025, inducementSet("<inducement type=\"prayers\" value=\"2\" uses=\"0\"/>"), NO_SET, TV, TV,
			GameOptionId.INDUCEMENT_PRAYERS_AVAILABLE_FOR_UNDERDOG, "false");

		IStep step = buy(StepId.BUY_INDUCEMENTS);

		assertEquals(TV + 2 * PRAYER_COST, reports(step, ReportPrayersAndInducementsBought.class).get(0).getNewTv());
		assertEquals(0, game.getTurnDataHome().getInducementSet().getInducements().length);

		IStep prayers = gameState.getStepStack().pop();
		assertEquals(StepId.PRAYERS, prayers.getId());
		prayers.start();
		assertEquals(2, Arrays.stream(gameState.getStepStack().toArray())
			.filter(pushedStep -> pushedStep.getId() == StepId.PRAYER).count());
	}

	@Test
	void bb2025NeverReportsNegativePettyCash() throws Exception {
		setUpGame(Rules.BB2025, inducementSet(WIZARD), NO_SET, TV, TV + 200000,
			GameOptionId.FREE_INDUCEMENT_CASH, "200000");

		buy(StepId.BUY_INDUCEMENTS);

		assertEquals(0, home().getPettyCashUsed());
	}

	@Test
	void bb2025LeavesStepWhenInducementsAreDisabledAndTeamValuesDiffer() throws Exception {
		setUpGame(Rules.BB2025, NO_SET, NO_SET, TV, TV + 100000, GameOptionId.INDUCEMENTS, "false");

		IStep step = buy(StepId.BUY_INDUCEMENTS);

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertEquals(0, home().getPettyCashUsed());
	}

	@Test
	void inducementsUnknownToTheRulesetAreIgnored() throws Exception {
		setUpGame(Rules.BB2025, inducementSet("<inducement type=\"igor\" value=\"1\" uses=\"0\"/>" + WIZARD), NO_SET, TV, TV);

		buy(StepId.BUY_INDUCEMENTS);

		Inducement[] inducements = game.getTurnDataHome().getInducementSet().getInducements();
		assertEquals(1, inducements.length);
		assertTrue(inducements[0].getType().hasUsage(Usage.SPELL));
	}

	@Test
	void teamKeepsPredefinedSetWhenReloaded() throws Exception {
		setUpGame(Rules.BB2025, inducementSet(WIZARD + STAR), NO_SET, TV, TV);

		Team reloadedHome = reload(game.getTeamHome());
		Team reloadedAway = reload(game.getTeamAway());

		assertNotNull(reloadedHome.getInducementSet());
		assertEquals(1, reloadedHome.getInducementSet().value(Usage.SPELL));
		assertArrayEquals(new String[]{STAR_ID}, reloadedHome.getInducementSet().getStarPlayerPositionIds());
		assertNull(reloadedAway.getInducementSet());
	}

	private void setUpGame(Rules rules, String homeSet, String awaySet, int homeTv, int awayTv, Object... options)
		throws Exception {
		FantasyFootballServer server = spy(new FantasyFootballServer(ServerMode.STANDALONE, new Properties()));
		doReturn(mock(ServerCommunication.class)).when(server).getCommunication();
		server.setDebugLog(mock(DebugLog.class));
		doReturn(mock(DbUpdater.class)).when(server).getDbUpdater();

		gameState = new GameState(server);
		game = gameState.getGame();
		addOption(GameOptionId.RULESVERSION, rules.name());
		addOption(GameOptionId.USE_PREDEFINED_INDUCEMENTS, "true");
		for (int i = 0; i < options.length; i += 2) {
			addOption((GameOptionId) options[i], (String) options[i + 1]);
		}
		gameState.initRulesDependentMembers();
		game.initializeRules();
		game.setTeamHome(createTeam("home", homeSet, homeTv));
		game.setTeamAway(createTeam("away", awaySet, awayTv));
	}

	private void addOption(GameOptionId id, String value) {
		IGameOption option = new GameOptionFactory().createGameOption(id);
		option.setValue(value);
		game.getOptions().addOption(option);
	}

	private Team createTeam(String id, String inducementSet, int teamValue) {
		Team team = new Team(game.getRules());
		parse("<team id=\"" + id + "\"><name>" + id + "</name><currentTeamValue>" + teamValue + "</currentTeamValue>" +
			"<treasury>500000</treasury>" + inducementSet + "</team>", team);
		Roster roster = new Roster();
		parse("<roster id=\"roster\"><name>Roster</name><position id=\"" + STAR_ID + "\"><quantity>1</quantity>" +
			"<name>" + STAR_NAME + "</name><type>Star</type><cost>" + STAR_COST + "</cost></position></roster>", roster);
		team.updateRoster(roster, game.getRules());
		return team;
	}

	private void parse(String xml, IXmlReadable target) {
		XmlHandler.parse(game, new InputSource(new StringReader(xml)), target);
	}

	private String inducementSet(String content) {
		return "<inducementSet>" + content + "</inducementSet>";
	}

	private Team reload(Team team) {
		return new Team(game.getRules()).initFrom(game.getRules(), team.toJsonValue());
	}

	private IStep buy(StepId stepId) {
		createStep(StepId.PETTY_CASH).start();
		IStep step = createStep(stepId);
		step.start();
		return step;
	}

	private IStep buyBb2016(int homeGold) {
		IStep step = createStep(StepId.BUY_INDUCEMENTS);
		step.setParameter(StepParameter.from(StepParameterKey.INDUCEMENT_GOLD_HOME, homeGold));
		step.setParameter(StepParameter.from(StepParameterKey.INDUCEMENT_GOLD_AWAY, 0));
		step.start();
		return step;
	}

	private IStep createStep(StepId stepId) {
		return gameState.getStepFactory().create(stepId, null, null);
	}

	private <T extends IReport> List<T> reports(IStep step, Class<T> type) {
		return Arrays.stream(step.getResult().getReportList().getReports())
			.filter(type::isInstance).map(type::cast).collect(Collectors.toCollection(ArrayList::new));
	}

	private void assertTreasuryIsNotCharged(Rules rules, StepId buyStep) throws Exception {
		String set = inducementSet(WIZARD + STAR);

		setUpGame(rules, set, set, TV + 100000, TV);
		buy(buyStep);
		assertEquals(0, home().getTreasurySpentOnInducements());
		assertEquals(0, away().getTreasurySpentOnInducements());

		setUpGame(rules, set, set, TV + 100000, TV, GameOptionId.INDUCEMENTS_ALWAYS_USE_TREASURY, "true");
		buy(buyStep);
		assertEquals(0, home().getTreasurySpentOnInducements());
		assertEquals(0, away().getTreasurySpentOnInducements());
	}

	private void assertStarOnHomeTeam() {
		assertEquals(STAR_NAME, Arrays.stream(game.getTeamHome().getPlayers()).map(Player::getName)
			.collect(Collectors.joining(",")));
		assertEquals(1, game.getTurnDataHome().getInducementSet().value(Usage.STAR));
	}

	private void assertStarOnNeitherTeam() {
		assertEquals(0, game.getTeamHome().getPlayers().length);
		assertEquals(0, game.getTeamAway().getPlayers().length);
		assertEquals(0, game.getTurnDataHome().getInducementSet().value(Usage.STAR));
		assertEquals(0, game.getTurnDataAway().getInducementSet().value(Usage.STAR));
	}

	private TeamResult home() {
		return game.getGameResult().getTeamResultHome();
	}

	private TeamResult away() {
		return game.getGameResult().getTeamResultAway();
	}
}
