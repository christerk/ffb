package com.fumbbl.ffb.server.step.bb2025.command;

import com.eclipsesource.json.JsonObject;
import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.factory.ApothecaryModeFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.factory.bb2025.DeferredCommandFactory;
import com.fumbbl.ffb.server.factory.bb2025.DeferredCommandIdFactory;
import com.fumbbl.ffb.server.model.DropPlayerContext;
import com.fumbbl.ffb.server.model.DropPlayerContextBuilder;
import com.fumbbl.ffb.server.step.DeferredCommand;
import com.fumbbl.ffb.server.step.DeferredCommandId;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuickBiteBallCommandTest {

	private static final String BITER_ID = "biter";
	private static final FieldCoordinate BITER_COORDINATE = new FieldCoordinate(10, 7);

	private IStep step;
	private Game game;
	private FieldModel fieldModel;
	private Team biterTeam;

	@BeforeEach
	void setUp() {
		step = mock(IStep.class);
		GameState gameState = mock(GameState.class);
		game = mock(Game.class);
		fieldModel = mock(FieldModel.class);
		Player<?> biter = mock(Player.class);
		biterTeam = mock(Team.class);
		when(step.getGameState()).thenReturn(gameState);
		when(gameState.getGame()).thenReturn(game);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getPlayerById(BITER_ID)).thenAnswer(invocation -> biter);
		when(biter.getTeam()).thenReturn(biterTeam);
		when(fieldModel.getPlayerCoordinate(biter)).thenReturn(BITER_COORDINATE);
		when(fieldModel.getBallCoordinate()).thenReturn(BITER_COORDINATE);
		when(game.getTurnMode()).thenReturn(TurnMode.REGULAR);
	}

	@Test
	void biterOfActingTeamTakesBallAndRevertsTurnover() {
		when(game.getActingTeam()).thenReturn(biterTeam);

		new QuickBiteBallCommand(BITER_ID).execute(step);

		verify(fieldModel).setBallCoordinate(BITER_COORDINATE);
		Map<StepParameterKey, Object> published = published();
		assertEquals(BITER_ID, published.get(StepParameterKey.PLAYER_ID));
		assertEquals(true, published.get(StepParameterKey.REVERT_END_TURN));
	}

	@Test
	void biterOfOtherTeamTakesBallWithoutRevertingTurnover() {
		when(game.getActingTeam()).thenReturn(mock(Team.class));

		new QuickBiteBallCommand(BITER_ID).execute(step);

		Map<StepParameterKey, Object> published = published();
		assertEquals(BITER_ID, published.get(StepParameterKey.PLAYER_ID));
		assertFalse(published.containsKey(StepParameterKey.REVERT_END_TURN));
	}

	@Test
	void dropPlayerContextKeepsCommandThroughJson() {
		IFactorySource source = mock(IFactorySource.class);
		DeferredCommandFactory commandFactory = mock(DeferredCommandFactory.class);
		when(commandFactory.forId(DeferredCommandId.QUICK_BITE_BALL)).thenAnswer(invocation -> new QuickBiteBallCommand());
		doReturn(commandFactory).when(source).getFactory(FactoryType.Factory.DEFERRED_COMMAND);
		doReturn(new DeferredCommandIdFactory()).when(source).getFactory(FactoryType.Factory.DEFERRED_COMMAND_ID);
		doReturn(new ApothecaryModeFactory()).when(source).getFactory(FactoryType.Factory.APOTHECARY_MODE);
		when(source.forContext(any())).thenReturn(source);

		DropPlayerContext context = DropPlayerContextBuilder.builder().injuryResult(new InjuryResult())
			.playerId("catcher").apothecaryMode(ApothecaryMode.QUICK_BITE).requiresArmourBreak(true)
			.commandOnArmourBreak(new QuickBiteBallCommand(BITER_ID)).build();
		JsonObject json = context.toJsonValue();

		DropPlayerContext restored = new DropPlayerContext().initFrom(source, json);

		List<DeferredCommand> commands = restored.getCommandsOnArmourBreak();
		assertEquals(1, commands.size());
		assertTrue(commands.get(0) instanceof QuickBiteBallCommand);
		assertEquals(context.getCommandsOnArmourBreak().get(0).toJsonValue(), commands.get(0).toJsonValue());
	}

	private Map<StepParameterKey, Object> published() {
		ArgumentCaptor<StepParameter> captor = ArgumentCaptor.forClass(StepParameter.class);
		verify(step, atLeast(1)).publishParameter(captor.capture());
		return captor.getAllValues().stream().collect(Collectors.toMap(StepParameter::getKey, StepParameter::getValue));
	}
}
