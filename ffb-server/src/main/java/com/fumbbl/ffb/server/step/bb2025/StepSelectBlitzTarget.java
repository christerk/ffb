package com.fumbbl.ffb.server.step.bb2025;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.dialog.DialogConfirmEndActionParameter;
import com.fumbbl.ffb.dialog.DialogSelectBlitzTargetParameter;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.TargetSelectionState;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandActingPlayer;
import com.fumbbl.ffb.net.commands.ClientCommandTargetSelected;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.report.ReportSkillUse;
import com.fumbbl.ffb.report.mixed.ReportSelectBlitzTarget;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.factory.SequenceGeneratorFactory;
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
import com.fumbbl.ffb.server.step.bb2025.shared.DeclaredActionChange;
import com.fumbbl.ffb.server.step.generator.BalefulHex;
import com.fumbbl.ffb.server.step.generator.BlackInk;
import com.fumbbl.ffb.server.step.generator.CatchOfTheDay;
import com.fumbbl.ffb.server.step.generator.EndPlayerAction;
import com.fumbbl.ffb.server.step.generator.IllCarryYou;
import com.fumbbl.ffb.server.step.generator.LookIntoMyEyes;
import com.fumbbl.ffb.server.step.generator.RaidingParty;
import com.fumbbl.ffb.server.step.generator.Sequence;
import com.fumbbl.ffb.server.step.generator.SequenceGenerator;
import com.fumbbl.ffb.server.step.generator.ThenIStartedBlastin;
import com.fumbbl.ffb.server.step.generator.Treacherous;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.util.bb2025.SquigRageService;

import java.util.Arrays;

@RulesCollection(RulesCollection.Rules.BB2025)
public class StepSelectBlitzTarget extends AbstractStep {

	private final SquigRageService squigRageService = new SquigRageService();
	private final DeclaredActionChange declaredActionChange = new DeclaredActionChange();
	private String gotoLabelOnEnd;
	private String selectedPlayerId;
	private boolean confirmed, endPlayerAction, endTurn, checkForgo;
	private Skill usedSkill;

	public StepSelectBlitzTarget(GameState pGameState) {
		super(pGameState);
	}

	public StepSelectBlitzTarget(GameState pGameState, StepAction defaultStepResult) {
		super(pGameState, defaultStepResult);
	}

	@Override
	public StepId getId() {
		return StepId.SELECT_BLITZ_TARGET;
	}

	@Override
	public void init(StepParameterSet pParameterSet) {
		if (pParameterSet != null) {
			super.init(pParameterSet);
			for (StepParameter parameter : pParameterSet.values()) {
				if (parameter.getKey() == StepParameterKey.GOTO_LABEL_ON_END) {
					gotoLabelOnEnd = (String) parameter.getValue();
				}
			}
		}
	}

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand pReceivedCommand) {
		getResult().setNextAction(StepAction.CONTINUE);

		StepCommandStatus status = super.handleCommand(pReceivedCommand);
		if (status == StepCommandStatus.UNHANDLED_COMMAND) {
			switch (pReceivedCommand.getId()) {
				case CLIENT_TARGET_SELECTED:
					selectedPlayerId = ((ClientCommandTargetSelected) pReceivedCommand.getCommand()).getTargetPlayerId();
					status = StepCommandStatus.EXECUTE_STEP;
					break;
				case CLIENT_END_TURN:
					if (UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)) {
						endTurn = true;
						checkForgo = true;
						status = StepCommandStatus.EXECUTE_STEP;
					}
					break;
				case CLIENT_USE_SKILL:
					ClientCommandUseSkill commandUseSkill = (ClientCommandUseSkill) pReceivedCommand.getCommand();
					if (commandUseSkill.isSkillUsed()) {
						status = StepCommandStatus.SKIP_STEP;
						if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canStabTeamMateForBall)) {
							getGameState().pushCurrentStepOnStack();
							Treacherous generator = (Treacherous) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.Treacherous.name());
							generator.pushSequence(new Treacherous.SequenceParams(getGameState(), IStepLabel.SELECT));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canMoveOpenTeamMate)) {
							getGameState().pushCurrentStepOnStack();
							RaidingParty generator = (RaidingParty) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.RaidingParty.name());
							generator.pushSequence(new RaidingParty.SequenceParams(getGameState(), IStepLabel.SELECT, IStepLabel.SELECT));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canMakeOpponentMissTurn)) {
							getGameState().pushCurrentStepOnStack();
							BalefulHex generator = (BalefulHex) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.BalefulHex.name());
							generator.pushSequence(new BalefulHex.SequenceParams(getGameState(), IStepLabel.SELECT));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canStealBallFromOpponent)) {
							getGameState().pushCurrentStepOnStack();
							LookIntoMyEyes generator = (LookIntoMyEyes) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.LookIntoMyEyes.name());
							generator.pushSequence(new LookIntoMyEyes.SequenceParams(getGameState(), false, gotoLabelOnEnd));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canGazeAutomatically)) {
							Game game = getGameState().getGame();
							PlayerState playerState = game.getFieldModel().getPlayerState(game.getActingPlayer().getPlayer());
							getGameState().pushCurrentStepOnStack();
							BlackInk generator = (BlackInk) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.BlackInk.name());
							generator.pushSequence(new BlackInk.SequenceParams(getGameState(), gotoLabelOnEnd, playerState));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canBlastRemotePlayer)) {
							getGameState().pushCurrentStepOnStack();
							ThenIStartedBlastin generator = (ThenIStartedBlastin) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.ThenIStartedBlastin.name());
							generator.pushSequence(new ThenIStartedBlastin.SequenceParams(getGameState()));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canGetBallOnGround)) {
							getGameState().pushCurrentStepOnStack();
							CatchOfTheDay generator = (CatchOfTheDay) getGameState().getGame().getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.CatchOfTheDay.name());
							generator.pushSequence(new CatchOfTheDay.SequenceParams(getGameState(), gotoLabelOnEnd));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else if (commandUseSkill.getSkill().hasSkillProperty(NamedProperties.canCarryPartner)) {
							getGameState().pushCurrentStepOnStack();
							IllCarryYou generator = (IllCarryYou) getGameState().getGame()
								.getFactory(FactoryType.Factory.SEQUENCE_GENERATOR)
								.forName(SequenceGenerator.Type.IllCarryYou.name());
							generator.pushSequence(new SequenceGenerator.SequenceParams(getGameState()));
							getResult().setNextAction(StepAction.NEXT_STEP);
						} else {
							usedSkill = commandUseSkill.getSkill();
						}
					}
					break;
				case CLIENT_USE_TEAM_MATES_WISDOM:
					status = StepCommandStatus.SKIP_STEP;
					getGameState().pushCurrentStepOnStack();
					Sequence sequence = new Sequence(getGameState());
					sequence.add(StepId.WISDOM_OF_THE_WHITE_DWARF);
					getGameState().getStepStack().push(sequence.getSequence());
					getResult().setNextAction(StepAction.NEXT_STEP);
					break;
				case CLIENT_ACTING_PLAYER:
					// after rolling for Squig Rage the blitz may be changed into a different action before selecting a target
					Game game = getGameState().getGame();
					if (UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)
						&& declaredActionChange.isRequested(game, (ClientCommandActingPlayer) pReceivedCommand.getCommand())) {
						game.setTurnMode(game.getLastTurnMode());
						declaredActionChange.returnToActionSelection(this);
						status = StepCommandStatus.SKIP_STEP;
					}
					break;
				case CLIENT_CONFIRM: // confirms ending blitz action
					confirmed = true;
					status = StepCommandStatus.EXECUTE_STEP;
					break;
				default:
					break;
			}
		}
		if (status == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}
		return status;
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			switch (parameter.getKey()) {
				case END_PLAYER_ACTION:
					endPlayerAction = toPrimitive((Boolean) parameter.getValue());
					consume(parameter);
					return true;
				case END_TURN:
					endTurn = toPrimitive((Boolean) parameter.getValue());
					return true;
				default:
					return false;
			}
		}
		return false;
	}

	@Override
	public void start() {
		super.start();
		executeStep();
	}

	private void executeStep() {
		getResult().setNextAction(StepAction.CONTINUE);
		Game game = getGameState().getGame();
		if (endPlayerAction || endTurn) {
			game.setTurnMode(game.getLastTurnMode());
			getGameState().getStepStack().clear();
			SequenceGeneratorFactory factory = game.getFactory(FactoryType.Factory.SEQUENCE_GENERATOR);
			EndPlayerAction endGenerator = (EndPlayerAction) factory.forName(SequenceGenerator.Type.EndPlayerAction.name());
			endGenerator.pushSequence(new EndPlayerAction.SequenceParams(getGameState(), false, true, endTurn, checkForgo));
			getResult().setNextAction(StepAction.NEXT_STEP);
		} else if (selectedPlayerId == null) {
			if (hasStandingOpponents(game)) {
				game.setTurnMode(TurnMode.SELECT_BLITZ_TARGET);
				UtilServerDialog.showDialog(getGameState(), new DialogSelectBlitzTargetParameter(), false);
				getResult().setSound(SoundId.CLICK);
			} else {
				game.getFieldModel().setTargetSelectionState(new TargetSelectionState().skip());
				getResult().setNextAction(StepAction.NEXT_STEP);
			}
		} else {
			if (selectedPlayerId.equals(game.getActingPlayer().getPlayerId())) {
				// after rolling for Squig Rage clicking the player returns to the action selection, as the player stays activated
				if (declaredActionChange.canChange(game)) {
					declaredActionChange.withdraw(getGameState());
					game.setTurnMode(game.getLastTurnMode());
					UtilServerDialog.hideDialog(getGameState());
					getResult().setNextAction(StepAction.GOTO_LABEL, gotoLabelOnEnd);
				} else if (squigRageService.hasActedApartFromRoll(game.getActingPlayer()) && !confirmed) {
					UtilServerDialog.showDialog(getGameState(), new DialogConfirmEndActionParameter(game.getActingTeam().getId(), game.getActingPlayer().getPlayerAction()), false);
				} else {
					Skill carrySkill = game.getActingPlayer().getPlayer().getSkillWithProperty(NamedProperties.canCarryPartner);
					if (carrySkill != null && getGameState().getCarriedPlayer() != null) {
						UtilServerGame.undoPickUpPartner(getGameState(), game.getActingPlayer(), carrySkill);
					}
					game.setTurnMode(game.getLastTurnMode());
					game.getFieldModel().setTargetSelectionState(new TargetSelectionState().cancel());
					getResult().setNextAction(StepAction.GOTO_LABEL, gotoLabelOnEnd);
				}
			} else if (!game.getActingTeam().hasPlayer(game.getPlayerById(selectedPlayerId))) {
				game.setTurnMode(game.getLastTurnMode());
				Player<?> targetPlayer = game.getPlayerById(selectedPlayerId);
				PlayerState newState = game.getFieldModel().getPlayerState(targetPlayer).addSelectedBlitzTarget();
				game.getFieldModel().setPlayerState(targetPlayer, newState);
				TargetSelectionState targetSelectionState = new TargetSelectionState(selectedPlayerId);
				if (squigRageService.hasActedApartFromRoll(game.getActingPlayer())) {
					targetSelectionState.commit(getGameState().getGame());
				}
				game.getFieldModel().setTargetSelectionState(targetSelectionState.select());
				getResult().setSound(SoundId.CLICK);
				getResult().addReport(new ReportSelectBlitzTarget(game.getActingPlayer().getPlayerId(), selectedPlayerId));
				if (usedSkill != null) {
					targetSelectionState.addUsedSkill(usedSkill);
					if (usedSkill.getEnhancements() != null) {
						game.getFieldModel().addSkillEnhancements(game.getActingPlayer().getPlayer(), usedSkill);						
						if (usedSkill.hasSkillProperty(NamedProperties.canGainFrenzyForBlitz)) {
							getResult().addReport(new ReportSkillUse(game.getActingPlayer().getPlayerId(), usedSkill, true, SkillUse.GAIN_FRENZY_FOR_BLITZ));
						} 
						if (usedSkill.hasSkillProperty(NamedProperties.canGainClawsForBlitz)) {
							getResult().addReport(new ReportSkillUse(game.getActingPlayer().getPlayerId(), usedSkill, true, SkillUse.GAIN_CLAWS_FOR_BLITZ));
						}
						if (usedSkill.hasSkillProperty(NamedProperties.canAvoidDodging)) {
							getResult().addReport(new ReportSkillUse(game.getActingPlayer().getPlayerId(), usedSkill, true, SkillUse.AVOID_DODGING));
						}		
					}
				}
				getResult().setNextAction(StepAction.NEXT_STEP);
			} else {
				game.setTurnMode(game.getLastTurnMode());
				getResult().setNextAction(StepAction.NEXT_STEP);
			}

		}
	}

	private boolean hasStandingOpponents(Game game) {
		Team inactiveTeam = game.isHomePlaying() ? game.getTeamAway() : game.getTeamHome();

		return Arrays.stream(inactiveTeam.getPlayers()).filter(player -> FieldCoordinateBounds.FIELD.isInBounds(game.getFieldModel().getPlayerCoordinate(player)))
			.map(player -> game.getFieldModel().getPlayerState(player)).anyMatch(PlayerState::canBeBlocked);
	}

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.GOTO_LABEL_ON_END.addTo(jsonObject, gotoLabelOnEnd);
		IServerJsonOption.PLAYER_ID.addTo(jsonObject, selectedPlayerId);
		IServerJsonOption.END_PLAYER_ACTION.addTo(jsonObject, endPlayerAction);
		IServerJsonOption.END_TURN.addTo(jsonObject, endTurn);
		IServerJsonOption.SKILL.addTo(jsonObject, usedSkill);
		IServerJsonOption.CONFIRMED.addTo(jsonObject, confirmed);
		IServerJsonOption.CHECK_FORGO.addTo(jsonObject, checkForgo);
		return jsonObject;
	}

	@Override
	public StepSelectBlitzTarget initFrom(IFactorySource source, JsonValue jsonValue) {
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		super.initFrom(source, jsonObject);
		gotoLabelOnEnd = IServerJsonOption.GOTO_LABEL_ON_END.getFrom(source, jsonObject);
		selectedPlayerId = IServerJsonOption.PLAYER_ID.getFrom(source, jsonObject);
		endPlayerAction = IServerJsonOption.END_PLAYER_ACTION.getFrom(source, jsonObject);
		endTurn = IServerJsonOption.END_TURN.getFrom(source, jsonObject);
		usedSkill = (Skill) IServerJsonOption.SKILL.getFrom(source, jsonObject);
		confirmed = toPrimitive(IServerJsonOption.CONFIRMED.getFrom(source, jsonObject));
		checkForgo = toPrimitive(IServerJsonOption.CHECK_FORGO.getFrom(source, jsonObject));
		return this;
	}

}
