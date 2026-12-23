package com.fumbbl.ffb.server.step.bb2020.start;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.RulesCollection.Rules;
import com.fumbbl.ffb.dialog.DialogBuyCardsAndInducementsParameter;
import com.fumbbl.ffb.factory.GameOptionFactory;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.InducementSet;
import com.fumbbl.ffb.model.Roster;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandBuyInducements;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.IGameOption;
import com.fumbbl.ffb.server.DbUpdater;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.ServerMode;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.ServerCommunication;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.xml.XmlHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xml.sax.InputSource;

import java.io.StringReader;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/**
 * Reloads the step while the coaches select their inducements, the overdog (away) chooses before the underdog (home).
 */
class StepBuyCardsAndInducementsTest {

	private static final int TV = 1000000;
	private static final int TV_DIFFERENCE = 100000;
	private static final int WIZARD_COST = 150000;

	private GameState gameState;
	private Game game;

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = spy(new FantasyFootballServer(ServerMode.STANDALONE, new Properties()));
		doReturn(mock(ServerCommunication.class)).when(server).getCommunication();
		server.setDebugLog(mock(DebugLog.class));
		doReturn(mock(DbUpdater.class)).when(server).getDbUpdater();

		gameState = new GameState(server);
		game = gameState.getGame();
		addOption(GameOptionId.RULESVERSION, Rules.BB2020.name());
		gameState.initRulesDependentMembers();
		game.initializeRules();
		game.setTeamHome(createTeam("home", TV));
		game.setTeamAway(createTeam("away", TV + TV_DIFFERENCE));
	}

	@Test
	void underdogIsStillAskedWhenStepWasReloadedBeforeOverdogChose() {
		IStep reloaded = reload(startStep());
		reloaded.handleCommand(buy(game.getTeamAway(), new InducementSet()));

		assertNotEquals(StepAction.NEXT_STEP, reloaded.getResult().getNextAction());
		assertEquals(game.getTeamHome().getId(), dialogParameter().getTeamId());
	}

	@Test
	void overdogPurchaseIsKeptWhenStepWasReloadedDuringUnderdogSelection() {
		IStep step = startStep();
		step.handleCommand(buy(game.getTeamAway(), wizard()));

		IStep reloaded = reload(step);
		reloaded.handleCommand(buy(game.getTeamHome(), new InducementSet()));

		assertEquals(StepAction.NEXT_STEP, reloaded.getResult().getNextAction());
		assertEquals(WIZARD_COST, game.getGameResult().getTeamResultAway().getTreasurySpentOnInducements());
	}

	private IStep startStep() {
		gameState.getStepFactory().create(StepId.PETTY_CASH, null, null).start();
		IStep step = gameState.getStepFactory().create(StepId.BUY_CARDS_AND_INDUCEMENTS, null, null);
		step.start();
		return step;
	}

	private IStep reload(IStep step) {
		return gameState.getStepFactory().forJsonValue(game.getRules(), step.toJsonValue());
	}

	private DialogBuyCardsAndInducementsParameter dialogParameter() {
		return (DialogBuyCardsAndInducementsParameter) game.getDialogParameter();
	}

	private InducementSet wizard() {
		InducementTypeFactory factory = game.getFactory(FactoryType.Factory.INDUCEMENT_TYPE);
		InducementType type = factory.allTypes().stream().filter(inducementType -> inducementType.hasUsage(Usage.SPELL))
			.findFirst().orElseThrow(IllegalStateException::new);
		InducementSet inducementSet = new InducementSet();
		inducementSet.addInducement(new Inducement(type, 1));
		return inducementSet;
	}

	private ReceivedCommand buy(Team team, InducementSet inducementSet) {
		return new ReceivedCommand(new ClientCommandBuyInducements(team.getId(), 0, inducementSet, new String[0],
			new String[0], new Skill[0], new String[0]), null);
	}

	private void addOption(GameOptionId id, String value) {
		IGameOption option = new GameOptionFactory().createGameOption(id);
		option.setValue(value);
		game.getOptions().addOption(option);
	}

	private Team createTeam(String id, int teamValue) {
		Team team = new Team(game.getRules());
		XmlHandler.parse(game, new InputSource(new StringReader("<team id=\"" + id + "\"><name>" + id + "</name>" +
			"<currentTeamValue>" + teamValue + "</currentTeamValue><treasury>500000</treasury></team>")), team);
		Roster roster = new Roster();
		XmlHandler.parse(game, new InputSource(new StringReader("<roster id=\"roster\"><name>Roster</name></roster>")),
			roster);
		team.updateRoster(roster, game.getRules());
		return team;
	}
}
