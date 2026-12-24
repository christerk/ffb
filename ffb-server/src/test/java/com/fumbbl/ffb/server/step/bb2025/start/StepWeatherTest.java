package com.fumbbl.ffb.server.step.bb2025.start;

import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.dialog.DialogBuyPrayersAndInducementsParameter;
import com.fumbbl.ffb.dialog.DialogStartGameParameter;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.report.ReportId;
import com.fumbbl.ffb.server.DiceRoller;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameCache;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.StepAction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StepWeatherTest {

	private GameState gameState;
	private Game game;
	private FieldModel fieldModel;
	private GameCache gameCache;

	@BeforeEach
	void setUp() {
		gameState = mock(GameState.class);
		game = mock(Game.class);
		fieldModel = mock(FieldModel.class);
		gameCache = mock(GameCache.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		DiceRoller diceRoller = mock(DiceRoller.class);
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(gameState.getDiceRoller()).thenReturn(diceRoller);
		when(diceRoller.rollWeather()).thenReturn(new int[]{3, 4});
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(server.getGameCache()).thenReturn(gameCache);
	}

	@Test
	void rollsWeatherAndMarksFinishedStepAsCheckpoint() {
		StepWeather step = new StepWeather(gameState);

		step.start();

		verify(fieldModel).setWeather(Weather.NICE);
		assertTrue(step.getResult().getReportList().hasReport(ReportId.WEATHER));
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertTrue(step.getResult().isCheckpoint());
	}

	@Test
	void leavesPersistingToTheStepExecutor() {
		new StepWeather(gameState).start();

		verify(gameCache, never()).queueDbUpdate(any(), anyBoolean());
	}

	@Test
	void clearsStartGameDialog() {
		when(game.getDialogParameter()).thenReturn(new DialogStartGameParameter());

		new StepWeather(gameState).start();

		verify(game).setDialogParameter(null);
	}

	@Test
	void keepsOtherDialogs() {
		when(game.getDialogParameter()).thenReturn(new DialogBuyPrayersAndInducementsParameter());

		new StepWeather(gameState).start();

		verify(game, never()).setDialogParameter(any());
	}
}
