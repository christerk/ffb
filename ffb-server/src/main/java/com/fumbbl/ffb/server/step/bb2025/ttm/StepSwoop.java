package com.fumbbl.ffb.server.step.bb2025.ttm;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.Direction;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.ReRollSource;
import com.fumbbl.ffb.ReRolledAction;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.model.Animation;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.NetCommandId;
import com.fumbbl.ffb.net.commands.ClientCommandSwoop;
import com.fumbbl.ffb.net.commands.ClientCommandUseReRoll;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.report.ReportSkillUse;
import com.fumbbl.ffb.server.ActionStatus;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepException;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.util.OfferedSkillService;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.server.util.UtilServerPlayerSwoop;
import com.fumbbl.ffb.util.UtilActingPlayer;

import java.util.Collections;
import java.util.List;

/**
 * Step in the move sequence to handle skill SWOOP.
 * <p>
 * Needs to be initialized with stepParameter THROWN_PLAYER_ID. Needs to be
 * initialized with stepParameter THROWN_PLAYER_STATE. Needs to be initialized
 * with stepParameter THROWN_PLAYER_HAS_BALL. Needs to be initialized with
 * stepParameter THROWN_PLAYER_COORDINATE. Needs to be initialized with
 * stepParameter THROW_SCATTER.
 * <p>
 * Sets stepParameter CATCH_SCATTER_THROW_IN_MODE for all steps on the stack.
 * Sets stepParameter DROP_TTM_PLAYER for all steps on the stack. Sets
 * stepParameter END_TURN for all steps on the stack. Sets stepParameter
 * INJURY_RESULT for all steps on the stack. Sets stepParameter
 * THROWIN_COORDINATE for all steps on the stack. Sets stepParameter
 * THROWN_PLAYER_ID for all steps on the stack. Sets stepParameter
 * THROWN_PLAYER_STATE for all steps on the stack. Sets stepParameter
 * THROWN_PLAYER_HAS_BALL for all steps on the stack. Sets stepParameter
 * THROWN_PLAYER_COORDINATE for all steps on the stack.
 *
 * @author Kalimar
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class StepSwoop extends AbstractStep {

	private final StepState state;

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand pReceivedCommand) {
		StepCommandStatus commandStatus = super.handleCommand(pReceivedCommand);

		if (commandStatus == StepCommandStatus.UNHANDLED_COMMAND) {
			if (pReceivedCommand.getId() == NetCommandId.CLIENT_USE_SKILL) {
				ClientCommandUseSkill useSkill = (ClientCommandUseSkill) pReceivedCommand.getCommand();
				if (isSkillChoiceAllowed(pReceivedCommand, useSkill)) {
					handleSkillChoice(useSkill);
					commandStatus = StepCommandStatus.EXECUTE_STEP;
				}
			} else if (pReceivedCommand.getId() == NetCommandId.CLIENT_SWOOP && state.coordinateTo == null) {
				ClientCommandSwoop swoopCommand = (ClientCommandSwoop) pReceivedCommand.getCommand();
				state.coordinateTo = swoopCommand.getTargetCoordinate();
				if (!UtilServerSteps.checkCommandIsFromHomePlayer(getGameState(), pReceivedCommand)) {
					state.coordinateTo = state.coordinateTo.transform();
				}
				executeSwoop();
			} else if (pReceivedCommand.getId() == NetCommandId.CLIENT_USE_RE_ROLL) {
				ClientCommandUseReRoll clientCommandUseReRoll = (ClientCommandUseReRoll) pReceivedCommand.getCommand();
				if (isReRollSourceOffered(clientCommandUseReRoll.getReRolledAction(), clientCommandUseReRoll.getReRollSource(), null)) {
					state.reRollSource = clientCommandUseReRoll.getReRollSource();
					state.reRolledAction = clientCommandUseReRoll.getReRolledAction();
					executeSwoop();
				}
			}
		}

		if (commandStatus == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}
		return commandStatus;
	}

	public StepSwoop(GameState pGameState) {
		super(pGameState);
		state = new StepState();
	}

	public StepId getId() {
		return StepId.SWOOP;
	}

	@Override
	public void init(StepParameterSet pParameterSet) {
		if (pParameterSet != null) {
			for (StepParameter parameter : pParameterSet.values()) {
				switch (parameter.getKey()) {
					// mandatory
					case THROWN_PLAYER_ID:
						state.thrownPlayerId = (String) parameter.getValue();
						break;
					// mandatory
					case THROWN_PLAYER_HAS_BALL:
						state.thrownPlayerHasBall = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
						break;
					// mandatory
					case THROWN_PLAYER_COORDINATE:
						state.thrownPlayerCoordinate = (FieldCoordinate) parameter.getValue();
						break;
					// mandatory
					case THROWN_PLAYER_STATE:
						state.thrownPlayerState = (PlayerState) parameter.getValue();
						break;
					// mandatory
					case THROW_SCATTER:
						state.throwScatter = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
						break;
					case GOTO_LABEL_ON_FALL_DOWN:
						state.goToLabelOnFallDown = (String) parameter.getValue();
						break;
					default:
						break;
				}
			}
		}
		if (state.thrownPlayerState == null) {
			throw new StepException("StepParameter " + StepParameterKey.THROWN_PLAYER_STATE + " is not initialized.");
		}
		if (state.thrownPlayerId == null) {
			throw new StepException("StepParameter " + StepParameterKey.THROWN_PLAYER_ID + " is not initialized.");
		}
		if (state.thrownPlayerCoordinate == null) {
			throw new StepException("StepParameter " + StepParameterKey.THROWN_PLAYER_COORDINATE + " is not initialized.");
		}
		if (state.goToLabelOnFallDown == null) {
			throw new StepException("StepParameter " + StepParameterKey.GOTO_LABEL_ON_FALL_DOWN + " is not initialized.");
		}
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			switch (parameter.getKey()) {
				case COORDINATE_FROM:
					state.coordinateFrom = (FieldCoordinate) parameter.getValue();
					return true;
				case COORDINATE_TO:
					state.coordinateTo = (FieldCoordinate) parameter.getValue();
					return true;
				case PASS_RESULT:
					state.passResult = (PassResult) parameter.getValue();
					return true;
				default:
					break;
			}
		}
		return false;
	}

	@Override
	public void start() {
		super.start();
		executeStep();
	}

	public static class StepState {
		public ActionStatus status;

		public String thrownPlayerId;
		public PlayerState thrownPlayerState;
		public boolean thrownPlayerHasBall;
		public FieldCoordinate thrownPlayerCoordinate;
		public boolean throwScatter;
		public PassResult passResult;
		public FieldCoordinate coordinateFrom;
		public FieldCoordinate coordinateTo;
		public String goToLabelOnFallDown;
		public Boolean usingSwoop;
		public Direction swoopDirection;
		public ReRolledAction reRolledAction;
		public ReRollSource reRollSource;
	}

	/**
	 * The choice can only be made once, by the active coach and for a skill offered by the current dialog.
	 */
	private boolean isSkillChoiceAllowed(ReceivedCommand receivedCommand, ClientCommandUseSkill useSkill) {
		return state.usingSwoop == null
			&& new OfferedSkillService().isOffered(getGameState().getGame(), useSkill.getSkill())
			&& UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), receivedCommand);
	}

	/**
	 * On a superb throw the coach decides about Swoop and the reduced scatter of Bullseye at once, as a swoop replaces
	 * the scatter.
	 */
	private void handleSkillChoice(ClientCommandUseSkill useSkill) {
		Skill bullseye = findBullseye();
		boolean usingBullseye = bullseye != null && useSkill.isSkillUsed() && bullseye.equals(useSkill.getSkill());
		state.usingSwoop = useSkill.isSkillUsed() && !usingBullseye;
		if (bullseye != null && !state.usingSwoop) {
			getResult().addReport(new ReportSkillUse(getGameState().getGame().getActingPlayer().getPlayerId(), bullseye,
				usingBullseye, SkillUse.REDUCE_TTM_SCATTER));
			publishParameter(new StepParameter(StepParameterKey.USING_BULLSEYE, usingBullseye));
		}
	}

	/**
	 * @return the skill of the thrower that reduces the scatters of this throw, null if there is none
	 */
	private Skill findBullseye() {
		Player<?> thrower = getGameState().getGame().getActingPlayer().getPlayer();
		return state.passResult == PassResult.ACCURATE
			? thrower.getSkillWithProperty(NamedProperties.reducesTtmScatterOnSuperbThrow) : null;
	}

	private void executeSwoop() {
		getGameState().executeStepHooks(this, state);
	}

	private void executeStep() {
		GameState gameState = getGameState();
		Game game = gameState.getGame();

		Player<?> thrownPlayer = game.getPlayerById(state.thrownPlayerId);
		if ((thrownPlayer == null) || (state.thrownPlayerCoordinate == null)) {
			getResult().setNextAction(StepAction.NEXT_STEP);
			return;
		}

		if (state.usingSwoop == null) {
			Skill bullseye = findBullseye();
			List<String> messages = bullseye == null ? null : Collections.singletonList(
				"Swoop replaces the scatter, " + bullseye.getName() + " scatters the player only twice.");
			UtilServerDialog.showDialog(gameState,
				new DialogSkillUseParameter(thrownPlayer.getId(),
					thrownPlayer.getSkillWithProperty(NamedProperties.ttmScattersInSingleDirection), 0, bullseye, null, null,
					false, null, messages),
				!game.getActingTeam().hasPlayer(thrownPlayer));
			return;
		}
		if (!state.usingSwoop) {
			publishParameter(new StepParameter(StepParameterKey.USING_SWOOP, false));
			getResult().setNextAction(StepAction.NEXT_STEP);
			return;
		}

		FieldCoordinate passCoordinate;
		if (state.throwScatter) {
			game.getFieldModel().setRangeRuler(null);
			game.getFieldModel().clearMoveSquares();
			passCoordinate = game.getPassCoordinate();

			// Render flying animation
			getResult().setAnimation(
				new Animation(state.thrownPlayerCoordinate, passCoordinate, state.thrownPlayerId, state.thrownPlayerHasBall));
			UtilServerGame.syncGameModel(this);

			// Move player
			game.getFieldModel().setPlayerCoordinate(thrownPlayer, passCoordinate);
			UtilActingPlayer.changeActingPlayer(game, state.thrownPlayerId, PlayerAction.SWOOP, false);
			if (gameState.getBlitzTurnState() != null) {
				gameState.getBlitzTurnState().changeActingPlayer();
			}
			if (state.thrownPlayerHasBall) {
				game.getFieldModel().setBallCoordinate(passCoordinate);
			}
			game.getActingPlayer().setCurrentMove(thrownPlayer.getMovementWithModifiers() - 3);

			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_ID, state.thrownPlayerId));
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_STATE, state.thrownPlayerState));
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_HAS_BALL, state.thrownPlayerHasBall));

			UtilServerGame.syncGameModel(this);
		}

		if (state.coordinateTo == null) {
			UtilServerPlayerSwoop.updateSwoopSquares(gameState, thrownPlayer);
			publishParameter(new StepParameter(StepParameterKey.USING_SWOOP, true));
		}
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.THROWN_PLAYER_ID.addTo(jsonObject, state.thrownPlayerId);
		IServerJsonOption.THROWN_PLAYER_STATE.addTo(jsonObject, state.thrownPlayerState);
		IServerJsonOption.THROWN_PLAYER_HAS_BALL.addTo(jsonObject, state.thrownPlayerHasBall);
		IServerJsonOption.THROWN_PLAYER_COORDINATE.addTo(jsonObject, state.thrownPlayerCoordinate);
		IServerJsonOption.THROW_SCATTER.addTo(jsonObject, state.throwScatter);
		IServerJsonOption.PASS_RESULT.addTo(jsonObject, state.passResult);
		IServerJsonOption.COORDINATE_FROM.addTo(jsonObject, state.coordinateFrom);
		IServerJsonOption.COORDINATE_TO.addTo(jsonObject, state.coordinateTo);
		IServerJsonOption.USING_SWOOP.addTo(jsonObject, state.usingSwoop);
		IServerJsonOption.DIRECTION.addTo(jsonObject, state.swoopDirection);
		IServerJsonOption.RE_ROLLED_ACTION.addTo(jsonObject, state.reRolledAction);
		IServerJsonOption.RE_ROLL_SOURCE.addTo(jsonObject, state.reRollSource);
		return jsonObject;
	}

	@Override
	public StepSwoop initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		state.thrownPlayerId = IServerJsonOption.THROWN_PLAYER_ID.getFrom(source, jsonObject);
		state.thrownPlayerState = IServerJsonOption.THROWN_PLAYER_STATE.getFrom(source, jsonObject);
		state.thrownPlayerHasBall = IServerJsonOption.THROWN_PLAYER_HAS_BALL.getFrom(source, jsonObject);
		state.thrownPlayerCoordinate = IServerJsonOption.THROWN_PLAYER_COORDINATE.getFrom(source, jsonObject);
		state.throwScatter = IServerJsonOption.THROW_SCATTER.getFrom(source, jsonObject);
		state.passResult = (PassResult) IServerJsonOption.PASS_RESULT.getFrom(source, jsonObject);
		state.coordinateFrom = IServerJsonOption.COORDINATE_FROM.getFrom(source, jsonObject);
		state.coordinateTo = IServerJsonOption.COORDINATE_TO.getFrom(source, jsonObject);
		state.usingSwoop = IServerJsonOption.USING_SWOOP.getFrom(source, jsonObject);
		state.swoopDirection = (Direction) IServerJsonOption.DIRECTION.getFrom(source, jsonObject);
		state.reRolledAction = (ReRolledAction) IServerJsonOption.RE_ROLLED_ACTION.getFrom(source, jsonObject);
		state.reRollSource = (ReRollSource) IServerJsonOption.RE_ROLL_SOURCE.getFrom(source, jsonObject);
		return this;
	}

}
