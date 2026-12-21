package com.fumbbl.ffb.server.step.bb2025.block;

import com.eclipsesource.json.JsonArray;
import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.CatchScatterThrowInMode;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.MoveSquare;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.dialog.DialogPickUpChoiceParameter;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Animation;
import com.fumbbl.ffb.model.AnimationType;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.net.NetCommandId;
import com.fumbbl.ffb.net.commands.ClientCommandFieldCoordinate;
import com.fumbbl.ffb.net.commands.ClientCommandPickUpChoice;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.report.bb2025.ReportChompRemoved;
import com.fumbbl.ffb.server.ActionStatus;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.IStepLabel;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.step.generator.Sequence;
import com.fumbbl.ffb.server.util.ServerUtilBlock;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.server.util.UtilServerPlayerMove;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.UtilCards;
import com.fumbbl.ffb.util.UtilPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static com.fumbbl.ffb.server.step.StepParameter.from;

/**
 * Step to handle the Trickster trait.
 * <p>
 * Used in block sequences and, initialized with stepParameter TRICKSTER_TRIGGER, before a Hypnotic Gaze or a star
 * player special rule targeting the Trickster player is resolved. May be initialized with stepParameter
 * TARGET_PLAYER_ID, otherwise the defender of the game is the targeted player.
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class StepTrickster extends AbstractStep {

	private boolean fUsingStab, usingChainsaw, usingVomit, withBall, usingBreatheFire, usingChomp;
	private TurnMode lastTurnMode;
	private final List<FieldCoordinate> eligibleSquares = new ArrayList<>();
	private Boolean usingTrickster;
	private FieldCoordinate toCoordinate;
	private ActionStatus actionStatus = ActionStatus.WAITING_FOR_SKILL_USE;
	private Boolean attemptPickUp;
	private PlayerState oldDefenderState;
	private TricksterTrigger trigger = TricksterTrigger.BLOCK;
	private String targetPlayerId;

	public StepTrickster(GameState pGameState) {
		super(pGameState);
	}

	@Override
	public void init(StepParameterSet parameterSet) {
		if (parameterSet != null) {
			for (StepParameter parameter : parameterSet.values()) {
				switch (parameter.getKey()) {
					case TRICKSTER_TRIGGER:
						trigger = (TricksterTrigger) parameter.getValue();
						break;
					case TARGET_PLAYER_ID:
						targetPlayerId = (String) parameter.getValue();
						break;
					default:
						break;
				}
			}
		}
	}

	public StepId getId() {
		return StepId.TRICKSTER;
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			switch (parameter.getKey()) {
				case USING_STAB:
					fUsingStab = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
					break;
				case USING_CHAINSAW:
					usingChainsaw = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
					break;
				case USING_VOMIT:
					usingVomit = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
					break;
				case USING_BREATHE_FIRE:
					usingBreatheFire = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
					break;
				case USING_CHOMP:
					usingChomp = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
					break;
				case OLD_DEFENDER_STATE:
					oldDefenderState = (PlayerState) parameter.getValue();
					break;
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

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand pReceivedCommand) {
		
		StepCommandStatus commandStatus;
		if (ActionStatus.SKILL_CHOICE_YES == actionStatus) {

			if (pReceivedCommand.getId() == NetCommandId.CLIENT_PICK_UP_CHOICE) {
				ClientCommandPickUpChoice pickUpChoice = (ClientCommandPickUpChoice) pReceivedCommand.getCommand();
				attemptPickUp = pickUpChoice.isChoicePickUp();
				UtilServerDialog.hideDialog(getGameState());
			}
			commandStatus = StepCommandStatus.EXECUTE_STEP;

		} else {
			commandStatus = super.handleCommand(pReceivedCommand);
			if (commandStatus == StepCommandStatus.UNHANDLED_COMMAND) {
				switch (pReceivedCommand.getId()) {
					case CLIENT_USE_SKILL:
						if (UtilServerSteps.checkCommandIsFromPassivePlayer(getGameState(), pReceivedCommand)) {
							ClientCommandUseSkill useSkillCommand = (ClientCommandUseSkill) pReceivedCommand.getCommand();
							if (useSkillCommand.getSkill().hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)) {

								usingTrickster = useSkillCommand.isSkillUsed();
								commandStatus = StepCommandStatus.EXECUTE_STEP;
								UtilServerDialog.hideDialog(getGameState());
							}
						}
						break;
					case CLIENT_FIELD_COORDINATE:
						if (UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)) {
							ClientCommandFieldCoordinate fieldCoordinateCommand = (ClientCommandFieldCoordinate) pReceivedCommand.getCommand();
							FieldCoordinate fieldCoordinate = fieldCoordinateCommand.getFieldCoordinate();
							if (UtilServerSteps.checkCommandIsFromAwayPlayer(getGameState(), pReceivedCommand)) {
								fieldCoordinate = fieldCoordinate.transform();
							}
							if (eligibleSquares.contains(fieldCoordinate)) {
								toCoordinate = fieldCoordinate;
								commandStatus = StepCommandStatus.EXECUTE_STEP;
							}
						}
						break;
					case CLIENT_END_TURN:
						if (UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)) {
							leave();
							commandStatus = StepCommandStatus.SKIP_STEP;
						}
						break;
					default:
						break;
				}
			}
		}
		if (commandStatus == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}
		return commandStatus;
	}

	private void executeStep() {
		Game game = getGameState().getGame();
		FieldModel fieldModel = game.getFieldModel();
		ActingPlayer actingPlayer = game.getActingPlayer();
		Player<?> defender = StringTool.isProvided(targetPlayerId) ? game.getPlayerById(targetPlayerId) : game.getDefender();
		if (defender == null || !fieldModel.getPlayerState(defender).hasTacklezones()) {
			usingTrickster = false;
		}

		if (usingTrickster == null) {

			boolean replacesBlock = usingChainsaw || usingVomit || fUsingStab || usingBreatheFire || usingChomp;
			if (defender.hasSkillProperty(NamedProperties.canMoveBeforeBeingBlocked)
				&& (trigger != TricksterTrigger.HYPNOTIC_GAZE || isGazeAttempted(game))
				&& (trigger != TricksterTrigger.BLOCK || replacesBlock || !UtilCards.cancelsSkill(actingPlayer.getPlayer(), defender.getSkillWithProperty(NamedProperties.canMoveBeforeBeingBlocked)))) {
				eligibleSquares.addAll(Arrays.stream(fieldModel.findAdjacentCoordinates(fieldModel.getPlayerCoordinate(actingPlayer.getPlayer()), FieldCoordinateBounds.FIELD, 1, false))
					.filter(coord -> fieldModel.getPlayer(coord) == null && !fieldModel.isBlockedForTrickster(coord)).collect(Collectors.toList()));

				if (eligibleSquares.isEmpty()) {
					getResult().setNextAction(StepAction.NEXT_STEP);
					return;
				}

				UtilServerDialog.showDialog(getGameState(), new DialogSkillUseParameter(defender.getId(),
					defender.getSkillWithProperty(NamedProperties.canMoveBeforeBeingBlocked), 0), true);

			} else {
				getResult().setNextAction(StepAction.NEXT_STEP);
			}
		} else if (usingTrickster) {
			if (toCoordinate == null) {
				lastTurnMode = game.getTurnMode();
				game.setTurnMode(TurnMode.TRICKSTER);
				game.setHomePlaying(!game.isHomePlaying());
				fieldModel.clearMoveSquares();
				fieldModel.add(eligibleSquares.stream().map(coord -> new MoveSquare(coord, 0, 0))
					.toArray(MoveSquare[]::new));
			} else if (ActionStatus.WAITING_FOR_SKILL_USE == actionStatus) {
				withBall = UtilPlayer.hasBall(game,defender);
				FieldCoordinate defCoordinate = fieldModel.getPlayerCoordinate(defender);
				fieldModel.replaceMultiBlockTargetCoordinate(defCoordinate, toCoordinate);
				getResult().setAnimation(new Animation(AnimationType.TRICKSTER, defCoordinate, toCoordinate, defender.getId()));
				getResult().setNextAction(StepAction.NEXT_STEP_AND_REPEAT);
				actionStatus = ActionStatus.SKILL_CHOICE_YES;
				getGameState().pushCurrentStepOnStack();
			} else {
				fieldModel.releaseAllChomps(defender)
					.forEach((playerId, released) -> getResult().addReport(new ReportChompRemoved(playerId, released)));
				if (oldDefenderState != null && oldDefenderState.isChomped() && !fieldModel.getPlayerState(defender).isChomped()) {
					// the stored state is restored during block resolution, it must not bring back the released chomp
					oldDefenderState = oldDefenderState.changeChomped(false);
					publishParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, oldDefenderState));
				}
				fieldModel.setPlayerCoordinate(defender, toCoordinate);
				if (trigger == TricksterTrigger.BLOCK) {
					publishParameter(new StepParameter(StepParameterKey.DEFENDER_POSITION, toCoordinate));
				}
				ServerUtilBlock.updateDiceDecorations(getGameState());
				if (withBall) {
					fieldModel.setBallCoordinate(toCoordinate);
				}
				UtilServerGame.syncGameModel(this);
				if (!withBall && toCoordinate.equals(fieldModel.getBallCoordinate()) && fieldModel.isBallMoving()) {
					if (attemptPickUp == null) {
						UtilServerDialog.showDialog(getGameState(), new DialogPickUpChoiceParameter(), true);
						getResult().setNextAction(StepAction.CONTINUE);
						return;
					}
					if (trigger != TricksterTrigger.BLOCK) {
						pushPickUpSequence();
					}
					if (attemptPickUp) {
						publishParameter(new StepParameter(StepParameterKey.ATTEMPT_PICK_UP, true));
					} else {
						publishParameter(new StepParameter(StepParameterKey.ATTEMPT_PICK_UP, false));
						publishParameter(new StepParameter(StepParameterKey.CATCH_SCATTER_THROW_IN_MODE, CatchScatterThrowInMode.SCATTER_BALL));
					}
					publishParameter(new StepParameter(StepParameterKey.PLAYER_ON_BALL_ID, defender.getId()));
					publishParameter(new StepParameter(StepParameterKey.PICK_UP_OPTIONAL, true));
				}
				leave();
			}
		} else {
			getResult().setNextAction(StepAction.NEXT_STEP);
		}
	}

	private boolean isGazeAttempted(Game game) {
		ActingPlayer actingPlayer = game.getActingPlayer();
		Player<?> defender = game.getDefender();
		return actingPlayer.getPlayerAction() == PlayerAction.GAZE
			&& defender != null
			&& defender.getTeam() != actingPlayer.getPlayer().getTeam()
			&& UtilCards.getSkillWithProperty(actingPlayer.getPlayer(), NamedProperties.inflictsConfusion).isPresent()
			&& !UtilCards.hasSkillToCancelProperty(actingPlayer.getPlayer(), NamedProperties.inflictsConfusion);
	}

	/**
	 * Only block sequences contain the steps to handle a ball the Trickster player was placed on, otherwise they are
	 * pushed here, to be executed before the gaze or special rule is resolved.
	 */
	private void pushPickUpSequence() {
		Sequence sequence = new Sequence(getGameState());
		sequence.add(StepId.PICK_UP, from(StepParameterKey.GOTO_LABEL_ON_FAILURE, IStepLabel.SCATTER_BALL));
		sequence.add(StepId.CATCH_SCATTER_THROW_IN, IStepLabel.SCATTER_BALL);
		getGameState().getStepStack().push(sequence.getSequence());
	}

	private void leave() {
		Game game = getGameState().getGame();
		FieldModel fieldModel = game.getFieldModel();
		fieldModel.clearMoveSquares();
		game.setHomePlaying(!game.isHomePlaying());
		game.setTurnMode(lastTurnMode);
		if (trigger == TricksterTrigger.STAR_PLAYER_RULE) {
			// the acting player may continue the action after the special rule, so restore the cleared move squares
			UtilServerPlayerMove.updateMoveSquares(getGameState(), game.getActingPlayer().isJumping());
		}
		getResult().setNextAction(StepAction.NEXT_STEP);
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.USING_STAB.addTo(jsonObject, fUsingStab);
		IServerJsonOption.USING_CHAINSAW.addTo(jsonObject, usingChainsaw);
		IServerJsonOption.USING_VOMIT.addTo(jsonObject, usingVomit);
		IServerJsonOption.USING_BREATHE_FIRE.addTo(jsonObject, usingBreatheFire);
		IServerJsonOption.USING_CHOMP.addTo(jsonObject, usingChomp);
		IServerJsonOption.LAST_TURN_MODE.addTo(jsonObject, lastTurnMode);
		JsonArray jsonArray = new JsonArray();
		eligibleSquares.stream().map(FieldCoordinate::toJsonValue).forEach(jsonArray::add);
		IServerJsonOption.FIELD_COORDINATES.addTo(jsonObject, jsonArray);

		IServerJsonOption.USING_TRICKSTER.addTo(jsonObject, usingTrickster);
		IServerJsonOption.COORDINATE_TO.addTo(jsonObject, toCoordinate);
		IServerJsonOption.STATUS.addTo(jsonObject, actionStatus.name());
		IServerJsonOption.WITH_BALL.addTo(jsonObject, withBall);
		IServerJsonOption.ATTEMPT_PICK_UP.addTo(jsonObject, attemptPickUp);
		IServerJsonOption.OLD_DEFENDER_STATE.addTo(jsonObject, oldDefenderState);
		IServerJsonOption.TRICKSTER_TRIGGER.addTo(jsonObject, trigger.name());
		IServerJsonOption.TARGET_PLAYER_ID.addTo(jsonObject, targetPlayerId);
		return jsonObject;
	}

	@Override
	public StepTrickster initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		fUsingStab = IServerJsonOption.USING_STAB.getFrom(source, jsonObject);
		usingChainsaw = IServerJsonOption.USING_CHAINSAW.getFrom(source, jsonObject);
		usingVomit = IServerJsonOption.USING_VOMIT.getFrom(source, jsonObject);
		if (IServerJsonOption.LAST_TURN_MODE.isDefinedIn(jsonObject)) {
			lastTurnMode = (TurnMode) IServerJsonOption.LAST_TURN_MODE.getFrom(source, jsonObject);
		}

		JsonArray jsonArray = IServerJsonOption.FIELD_COORDINATES.getFrom(source, jsonObject);
		if (jsonArray != null) {
			eligibleSquares.clear();
			jsonArray.values().stream().map(value -> new FieldCoordinate().initFrom(source, value)).forEach(eligibleSquares::add);
		}

		usingTrickster = IServerJsonOption.USING_TRICKSTER.getFrom(source, jsonObject);
		toCoordinate = IServerJsonOption.COORDINATE_TO.getFrom(source, jsonObject);
		actionStatus = ActionStatus.valueOf(IServerJsonOption.STATUS.getFrom(source, jsonObject));
		withBall = IServerJsonOption.WITH_BALL.getFrom(source, jsonObject);
		usingBreatheFire = toPrimitive(IServerJsonOption.USING_BREATHE_FIRE.getFrom(source, jsonObject));
		attemptPickUp = IServerJsonOption.ATTEMPT_PICK_UP.getFrom(source, jsonObject);
		usingChomp = toPrimitive(IServerJsonOption.USING_CHOMP.getFrom(source, jsonObject));
		oldDefenderState = IServerJsonOption.OLD_DEFENDER_STATE.getFrom(source, jsonObject);
		String triggerName = IServerJsonOption.TRICKSTER_TRIGGER.getFrom(source, jsonObject);
		trigger = StringTool.isProvided(triggerName) ? TricksterTrigger.valueOf(triggerName) : TricksterTrigger.BLOCK;
		targetPlayerId = IServerJsonOption.TARGET_PLAYER_ID.getFrom(source, jsonObject);
		return this;
	}

}
