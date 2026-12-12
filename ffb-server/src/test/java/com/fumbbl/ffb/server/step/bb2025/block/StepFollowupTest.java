package com.fumbbl.ffb.server.step.bb2025.block;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.dialog.DialogFollowupChoiceParameter;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.server.DebugLog;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepStack;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerPlayerMove;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class StepFollowupTest {
	private static final PlayerState STANDING = new PlayerState(PlayerState.STANDING).changeActive(true);
	private static final FieldCoordinate DEFENDER_POSITION = new FieldCoordinate(11, 7);

	private final List<StepParameter> publishedParameters = new ArrayList<>();

	private ActingPlayer actingPlayer;
	private Player<?> attacker;
	private Skill squigRage;

	private MockedStatic<UtilServerDialog> utilServerDialog;
	private MockedStatic<UtilServerPlayerMove> utilServerPlayerMove;

	private StepFollowup step;

	@BeforeEach
	void setUp() {
		GameState gameState = mock(GameState.class);
		Game game = mock(Game.class);
		FieldModel fieldModel = mock(FieldModel.class);
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		StepStack stepStack = mock(StepStack.class);
		actingPlayer = mock(ActingPlayer.class);
		attacker = mock(Player.class);
		Player<?> defender = mock(Player.class);
		squigRage = mock(Skill.class);

		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getDebugLog()).thenReturn(mock(DebugLog.class));
		when(gameState.getStepStack()).thenReturn(stepStack);
		doAnswer(invocation -> publishedParameters.add(invocation.getArgument(0)))
			.when(stepStack).publishStepParameter(any());

		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		doReturn(defender).when(game).getDefender();
		doReturn(attacker).when(actingPlayer).getPlayer();
		when(fieldModel.getPlayerState(attacker)).thenReturn(STANDING);
		when(fieldModel.getPlayerState(defender)).thenReturn(STANDING);
		when(fieldModel.getPlayerCoordinate(attacker)).thenReturn(new FieldCoordinate(10, 7));

		when(attacker.hasSkillProperty(NamedProperties.forceFollowup)).thenReturn(true);
		when(attacker.hasSkillProperty(NamedProperties.movesRandomly)).thenReturn(true);
		when(attacker.getSkillWithProperty(NamedProperties.requiresRageRollBeforeDeclaringAction)).thenReturn(squigRage);

		utilServerDialog = mockStatic(UtilServerDialog.class);
		utilServerPlayerMove = mockStatic(UtilServerPlayerMove.class);

		step = new StepFollowup(gameState);
		step.setParameter(new StepParameter(StepParameterKey.DEFENDER_POSITION, DEFENDER_POSITION));
		step.setParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, STANDING));
	}

	@AfterEach
	void tearDown() {
		utilServerDialog.close();
		utilServerPlayerMove.close();
	}

	@Test
	void ballAndChainBlockForcedBySquigRageOffersFollowupChoice() {
		givenBlockForcedBySquigRage();

		step.start();

		utilServerDialog.verify(() -> UtilServerDialog.showDialog(any(), any(DialogFollowupChoiceParameter.class),
			eq(false)));
		assertFalse(followupChoicePublished());
		assertEquals(StepAction.CONTINUE, step.getResult().getNextAction());
	}

	@Test
	void ballAndChainBlockForcedBySquigRageAllowsStayingInPlace() {
		givenBlockForcedBySquigRage();
		step.start();

		step.setParameter(new StepParameter(StepParameterKey.FOLLOWUP_CHOICE, false));
		step.start();

		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
		assertTrue(publishedParameters.stream().noneMatch(parameter ->
			parameter.getKey() == StepParameterKey.PLAYER_ENTERING_SQUARE));
	}

	@Test
	void ballAndChainFollowsUpWithoutSquigRage() {
		when(actingPlayer.getPlayerAction()).thenReturn(PlayerAction.MOVE);

		step.start();

		assertTrue(followupChoicePublished());
		utilServerDialog.verify(() -> UtilServerDialog.showDialog(any(), any(DialogFollowupChoiceParameter.class),
			anyBoolean()), never());
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	@Test
	void otherForcedFollowupStillAppliesToSquigRageBlock() {
		givenBlockForcedBySquigRage();
		when(attacker.hasSkillProperty(NamedProperties.movesRandomly)).thenReturn(false);

		step.start();

		assertTrue(followupChoicePublished());
		assertEquals(StepAction.NEXT_STEP, step.getResult().getNextAction());
	}

	private void givenBlockForcedBySquigRage() {
		when(actingPlayer.getPlayerAction()).thenReturn(PlayerAction.BLOCK);
		when(actingPlayer.isMustCompleteAction()).thenReturn(true);
		when(actingPlayer.isSkillUsed(squigRage)).thenReturn(true);
		when(actingPlayer.hasBlocked()).thenReturn(true);
	}

	private boolean followupChoicePublished() {
		return publishedParameters.stream().anyMatch(parameter ->
			parameter.getKey() == StepParameterKey.FOLLOWUP_CHOICE && Boolean.TRUE.equals(parameter.getValue()));
	}
}
