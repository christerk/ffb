package com.fumbbl.ffb.test.foul;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.dialog.DialogArgueTheCallParameter;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.net.commands.ClientCommandArgueTheCall;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepFactory;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A natural 1 when arguing the call after a foul always bans the coach, so Bribery and Corruption is used without asking.
 */
class BriberyAndCorruptionTest {

	private GameState state;
	private Game game;
	private InducementType reRoll;

	@BeforeEach
	void setUp() throws Exception {
		state = new GameStateBuilder(new TestServer().getGameState())
			.withRule("BB2025")
			.withBallAt(1, 1)
			.withTeam(true, team -> team.player("fouler", player -> player.at(7, 7).stats(6, 3, 3, 5, 8)))
			.withTeam(false, team -> team.player("victim", player -> player.at(8, 7).stats(6, 3, 3, 5, 8)))
			.build();
		game = state.getGame();
		game.setHomePlaying(true);
		game.setTurnMode(TurnMode.REGULAR);
		game.getActingPlayer().setPlayerId("fouler");
		game.getActingPlayer().setPlayerAction(PlayerAction.FOUL);
		game.getOptions().addOption(new GameOptionBoolean(GameOptionId.ARGUE_THE_CALL).setValue(true));
		reRoll = addInducement(Usage.REROLL_ARGUE);
	}

	@Test
	void naturalOneIsReRolledWithoutAsking() {
		assertDecided(argue(1, 6), StepAction.GOTO_LABEL);
		assertFalse(game.getTurnData().isCoachBanned());
	}

	@Test
	void naturalOneIsReRolledWithoutAskingDespiteBiasedReferee() {
		addInducement(Usage.ADD_TO_ARGUE_ROLL);

		assertDecided(argue(1, 6), StepAction.GOTO_LABEL);
		assertFalse(game.getTurnData().isCoachBanned());
	}

	@Test
	void secondNaturalOneBansTheCoach() {
		assertDecided(argue(1, 1), StepAction.NEXT_STEP);
		assertTrue(game.getTurnData().isCoachBanned());
	}

	private InducementType addInducement(Usage usage) {
		InducementType type = game.<InducementTypeFactory>getFactory(FactoryType.Factory.INDUCEMENT_TYPE).allTypes()
			.stream().filter(candidate -> candidate.hasUsage(usage)).findFirst()
			.orElseThrow(() -> new IllegalStateException("No inducement for " + usage));
		game.getTurnDataHome().getInducementSet().addInducement(new Inducement(type, 1));
		return type;
	}

	private IStep argue(int... rolls) {
		StepParameterSet parameters = new StepParameterSet();
		parameters.add(StepParameter.from(StepParameterKey.GOTO_LABEL_ON_END, "end"));
		IStep step = new StepFactory(state).create(StepId.BRIBES, null, parameters);
		step.start();
		assertTrue(game.getDialogParameter() instanceof DialogArgueTheCallParameter);
		TestRolls.on(state).general(rolls);
		step.handleCommand(new ReceivedCommand(new ClientCommandArgueTheCall("fouler"), null));
		return step;
	}

	private void assertDecided(IStep step, StepAction expected) {
		assertNull(game.getDialogParameter());
		assertEquals(expected, step.getResult().getNextAction());
		assertFalse(game.getTurnDataHome().getInducementSet().hasUsesLeft(reRoll));
	}
}
