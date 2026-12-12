package com.fumbbl.ffb.server.step.bb2025;

import com.eclipsesource.json.JsonArray;
import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerChoiceMode;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.dialog.DialogPlayerChoiceParameter;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandPlayerChoice;
import com.fumbbl.ffb.report.ReportSkillUse;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.util.ServerUtilBlock;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerPlayerMove;
import com.fumbbl.ffb.server.util.bb2025.TricksterService;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.UtilCards;
import com.fumbbl.ffb.util.UtilPlayer;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RulesCollection(RulesCollection.Rules.BB2025)
public class StepBlackInk extends AbstractStep {

	private boolean endPlayerAction, endTurn, tricksterHandled;
	private String goToLabelOnFailure, playerId;
	private PlayerState oldPlayerState;

	public StepBlackInk(GameState pGameState) {
		super(pGameState);
	}

	@Override
	public StepId getId() {
		return StepId.BLACK_INK;
	}

	@Override
	public void init(StepParameterSet pParameterSet) {
		super.init(pParameterSet);
		if (pParameterSet != null) {
			Arrays.stream(pParameterSet.values()).forEach(parameter -> {
				switch (parameter.getKey()) {
					case GOTO_LABEL_ON_FAILURE:
						goToLabelOnFailure = (String) parameter.getValue();
						break;
					case OLD_PLAYER_STATE:
						oldPlayerState = (PlayerState) parameter.getValue();
						break;
					default:
						break;
				}
			});
		}
	}

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand pReceivedCommand) {
		StepCommandStatus commandStatus = super.handleCommand(pReceivedCommand);

		if (commandStatus == StepCommandStatus.UNHANDLED_COMMAND) {
			switch (pReceivedCommand.getId()) {
				case CLIENT_PLAYER_CHOICE:
					ClientCommandPlayerChoice clientCommandPlayerChoice = (ClientCommandPlayerChoice) pReceivedCommand.getCommand();
					if (StringTool.isProvided(clientCommandPlayerChoice.getPlayerId())) {
						playerId = clientCommandPlayerChoice.getPlayerId();
						commandStatus = StepCommandStatus.EXECUTE_STEP;
					} else {
						commandStatus = StepCommandStatus.SKIP_STEP;
						Game game = getGameState().getGame();
						ActingPlayer actingPlayer = game.getActingPlayer();
						getResult().addReport(new ReportSkillUse(actingPlayer.getPlayerId(), actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canGazeAutomatically), false, SkillUse.DISTRACT_OPPONENT));
						getResult().setNextAction(StepAction.NEXT_STEP);
						if (!actingPlayer.hasActed()) {
							game.getFieldModel().setPlayerState(actingPlayer.getPlayer(), oldPlayerState);
						}
					}
					break;
				case CLIENT_END_TURN:
					if (UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)) {
						endTurn = true;
						commandStatus = StepCommandStatus.EXECUTE_STEP;
					}
					break;
				default:
					break;
			}
		}

		if (commandStatus == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}

		return commandStatus;
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if (parameter != null) {
			switch (parameter.getKey()) {
				case END_TURN:
					endTurn = toPrimitive((Boolean) parameter.getValue());
					return true;
				case END_PLAYER_ACTION:
					endPlayerAction = toPrimitive((Boolean) parameter.getValue());
					return true;
				default:
					break;
			}
		}

		return super.setParameter(parameter);
	}

	@Override
	public void start() {
		super.start();
		executeStep();
	}

	private void executeStep() {

		getResult().setNextAction(StepAction.NEXT_STEP);

		Game game = getGameState().getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		Skill skill = UtilCards.getUnusedSkillWithProperty(actingPlayer, NamedProperties.canGazeAutomatically);
		if (skill != null) {

			if (endTurn || endPlayerAction || actingPlayer.isStandingUp()) {
				getResult().setNextAction(StepAction.GOTO_LABEL, goToLabelOnFailure);
				return;
			}

			if (!StringTool.isProvided(playerId)) {
				List<Player<?>> eligiblePlayers = findPlayers(game, actingPlayer.getPlayer());

				if (eligiblePlayers.isEmpty()) {
					return;
				}
				getResult().addReport(new ReportSkillUse(actingPlayer.getPlayerId(), skill, true, SkillUse.DISTRACT_OPPONENT));

				UtilServerDialog.showDialog(getGameState(),
					new DialogPlayerChoiceParameter(game.getActingTeam().getId(), PlayerChoiceMode.BLACK_INK, eligiblePlayers.toArray(new Player<?>[0]), null, 1), false);
				getResult().setNextAction(StepAction.CONTINUE);
				return;
			}

			FieldModel fieldModel = game.getFieldModel();
			Player<?> player = game.getPlayerById(playerId);

			if (!tricksterHandled) {
				tricksterHandled = true;
				if (new TricksterService().pushTricksterForStarPlayerRule(getGameState(), player)) {
					return;
				}
			}


			if (StringTool.isProvided(playerId)) {

				getResult().setSound(SoundId.HYPNO);
				fieldModel.setPlayerState(player, fieldModel.getPlayerState(player).changeConfused(true));
				actingPlayer.markSkillUsed(skill);
				UtilServerPlayerMove.updateMoveSquares(getGameState(), game.getActingPlayer().isJumping());
				ServerUtilBlock.updateDiceDecorations(getGameState());

			}
		}
	}

	private List<Player<?>> findPlayers(Game game, Player<?> player) {
		FieldModel fieldModel = game.getFieldModel();
		FieldCoordinate playerCoordinate = fieldModel.getPlayerCoordinate(player);

		return Arrays.stream(UtilPlayer.findAdjacentStandingOrPronePlayers(game, game.getOtherTeam(game.getActingTeam()), playerCoordinate))
			.filter(opponent -> !fieldModel.getPlayerState(opponent).isDistracted()).collect(Collectors.toList());
	}


	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.END_TURN.addTo(jsonObject, endTurn);
		IServerJsonOption.END_PLAYER_ACTION.addTo(jsonObject, endPlayerAction);
		IServerJsonOption.GOTO_LABEL_ON_FAILURE.addTo(jsonObject, goToLabelOnFailure);
		IServerJsonOption.PLAYER_ID.addTo(jsonObject, playerId);
		IServerJsonOption.TRICKSTER_HANDLED.addTo(jsonObject, tricksterHandled);
		JsonArray jsonArray = new JsonArray();
		IServerJsonOption.MOVE_SQUARE_ARRAY.addTo(jsonObject, jsonArray);
		IServerJsonOption.PLAYER_STATE_OLD.addTo(jsonObject, oldPlayerState);
		return jsonObject;
	}

	@Override
	public AbstractStep initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		endPlayerAction = IServerJsonOption.END_PLAYER_ACTION.getFrom(source, jsonObject);
		endTurn = IServerJsonOption.END_TURN.getFrom(source, jsonObject);
		goToLabelOnFailure = IServerJsonOption.GOTO_LABEL_ON_FAILURE.getFrom(source, jsonObject);
		playerId = IServerJsonOption.PLAYER_ID.getFrom(source, jsonObject);
		tricksterHandled = toPrimitive(IServerJsonOption.TRICKSTER_HANDLED.getFrom(source, jsonObject));
		oldPlayerState = IServerJsonOption.PLAYER_STATE_OLD.getFrom(source, jsonObject);
		return this;
	}
}
