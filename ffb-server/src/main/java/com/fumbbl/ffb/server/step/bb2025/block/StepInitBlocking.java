package com.fumbbl.ffb.server.step.bb2025.block;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.TargetSelectionState;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.net.commands.ClientCommandActingPlayer;
import com.fumbbl.ffb.net.commands.ClientCommandBlock;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.BlockCommandValidator;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepException;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.step.bb2025.BlitzTargetValidator;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.bb2025.TurnActionLimitService;

/**
 * Step to init the block sequence.
 * <p>
 * Needs to be initialized with stepParameter GOTO_LABEL_ON_END. May be
 * initialized with stepParameter BLOCK_DEFENDER_ID. May be initialized with
 * stepParameter USING_STAB.
 * <p>
 * Sets stepParameter DEFENDER_POSITION for all steps on the stack. Sets
 * stepParameter END_PLAYER_ACTION for all steps on the stack. Sets
 * stepParameter END_TURN for all steps on the stack. Sets stepParameter
 * OLD_DEFENDER_STATE for all steps on the stack. Sets stepParameter USING_STAB
 * for all steps on the stack.
 *
 * @author Kalimar
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class StepInitBlocking extends AbstractStep {

	private String fGotoLabelOnEnd;
	private String fBlockDefenderId;
	private boolean fUsingStab, usingChainsaw, usingVomit, usingBreatheFire, usingChomp;
	private String fMultiBlockDefenderId;
	private boolean fEndTurn;
	private boolean fEndPlayerAction;
	private boolean askForBlockKind, publishDefender;
	private final TurnActionLimitService turnActionLimitService = new TurnActionLimitService();

	public StepInitBlocking(GameState pGameState) {
		super(pGameState);
	}

	public StepId getId() {
		return StepId.INIT_BLOCKING;
	}

	@Override
	public void init(StepParameterSet pParameterSet) {
		if (pParameterSet != null) {
			for (StepParameter parameter : pParameterSet.values()) {
				switch (parameter.getKey()) {
					// mandatory
					case GOTO_LABEL_ON_END:
						fGotoLabelOnEnd = (String) parameter.getValue();
						break;
					// optional
					case BLOCK_DEFENDER_ID:
						fBlockDefenderId = (String) parameter.getValue();
						break;
					// optional
					case USING_STAB:
						fUsingStab = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
						break;
					// optional
					case USING_CHAINSAW:
						usingChainsaw = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
						break;
					// optional
					case USING_VOMIT:
						usingVomit = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
						break;
					// optional
					case USING_BREATHE_FIRE:
						usingBreatheFire = (parameter.getValue() != null) ? (Boolean) parameter.getValue() : false;
						break;
					// optional
					case MULTI_BLOCK_DEFENDER_ID:
						fMultiBlockDefenderId = (String) parameter.getValue();
						break;
					// optional
					case ASK_FOR_BLOCK_KIND:
						askForBlockKind = (boolean) parameter.getValue();
						break;
					// optional
					case PUBLISH_DEFENDER:
						publishDefender = (boolean) parameter.getValue();
						break;
					case USING_CHOMP:
						usingChomp = (boolean) parameter.getValue();
						break;
					default:
						break;
				}
			}
		}
		if (!StringTool.isProvided(fGotoLabelOnEnd)) {
			throw new StepException("StepParameter " + StepParameterKey.GOTO_LABEL_ON_END + " is not initialized.");
		}
	}

	@Override
	public void start() {
		super.start();
		executeStep();
	}

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand pReceivedCommand) {
		StepCommandStatus commandStatus = super.handleCommand(pReceivedCommand);
		if (commandStatus == StepCommandStatus.UNHANDLED_COMMAND && UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)) {
			switch (pReceivedCommand.getId()) {
				case CLIENT_BLOCK:
					ClientCommandBlock blockCommand = (ClientCommandBlock) pReceivedCommand.getCommand();
					// a block kind selection (Ball & Chain) is for the player that has been hit, who may not be the blitz target
					if (new BlockCommandValidator().isValid(getGameState(), blockCommand)
						&& ((fBlockDefenderId != null && fBlockDefenderId.equals(blockCommand.getDefenderId()))
						|| new BlitzTargetValidator().isValid(getGameState(), blockCommand))) {
						if ((fMultiBlockDefenderId == null) || !fMultiBlockDefenderId.equals(blockCommand.getDefenderId())) {
							fBlockDefenderId = blockCommand.getDefenderId();
							fUsingStab = blockCommand.isUsingStab();
							usingChainsaw = blockCommand.isUsingChainsaw();
							usingVomit = blockCommand.isUsingVomit();
							usingBreatheFire = blockCommand.isUsingBreatheFire();
							usingChomp = blockCommand.isUsingChomp();
							commandStatus = StepCommandStatus.EXECUTE_STEP;
						}
					}
					break;
				case CLIENT_USE_SKILL:
					ClientCommandUseSkill useSkillCommand = (ClientCommandUseSkill) pReceivedCommand.getCommand();
					if (useSkillCommand.getSkill().hasSkillProperty(NamedProperties.canAddBlockDie) && useSkillCommand.isSkillUsed()) {
						TargetSelectionState targetSelectionState = getGameState().getGame().getFieldModel().getTargetSelectionState();
						targetSelectionState.addUsedSkill(useSkillCommand.getSkill());
						fBlockDefenderId = targetSelectionState.getSelectedPlayerId();
						fUsingStab = false;
						usingChainsaw = false;
						usingVomit = false;
						usingBreatheFire = false;
						usingChomp = false;
						commandStatus = StepCommandStatus.EXECUTE_STEP;
					}
					break;
				case CLIENT_END_TURN:
					if (UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), pReceivedCommand)) {
						fEndTurn = true;
						commandStatus = StepCommandStatus.EXECUTE_STEP;
					}
					break;
				case CLIENT_ACTING_PLAYER:
					ClientCommandActingPlayer actingPlayerCommand = (ClientCommandActingPlayer) pReceivedCommand.getCommand();
					if (StringTool.isProvided(actingPlayerCommand.getPlayerId())) {
						Game game = getGameState().getGame();
						if (!turnActionLimitService.isActionAvailable(game, game.getPlayerById(actingPlayerCommand.getPlayerId()),
							actingPlayerCommand.getPlayerAction())) {
							commandStatus = StepCommandStatus.SKIP_STEP;
							break;
						}
						UtilServerSteps.changePlayerAction(this, actingPlayerCommand.getPlayerId(),
							actingPlayerCommand.getPlayerAction(), actingPlayerCommand.isJumping());
					} else {
						fEndPlayerAction = true;
					}
					commandStatus = StepCommandStatus.EXECUTE_STEP;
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

	private void executeStep() {
		Game game = getGameState().getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (game.getTurnMode() == TurnMode.SELECT_BLOCK_KIND) {
			game.setTurnMode(game.getLastTurnMode());
		}
		if (fEndTurn) {
			publishParameter(new StepParameter(StepParameterKey.END_TURN, true));
			publishParameter(StepParameter.from(StepParameterKey.CHECK_FORGO, true));
			getResult().setNextAction(StepAction.GOTO_LABEL, fGotoLabelOnEnd);
		} else if (fEndPlayerAction) {
			publishParameter(new StepParameter(StepParameterKey.END_PLAYER_ACTION, true));
			getResult().setNextAction(StepAction.GOTO_LABEL, fGotoLabelOnEnd);
		} else if (actingPlayer.isSufferingBloodLust() && (actingPlayer.getPlayerAction() == PlayerAction.MOVE || actingPlayer.getPlayerAction() == PlayerAction.BLITZ_MOVE)) {
			getResult().setNextAction(StepAction.GOTO_LABEL, fGotoLabelOnEnd);
		} else {
			Player<?> defender = game.getPlayerById(fBlockDefenderId);
			if (defender != null) {
				if (askForBlockKind) {
					game.setTurnMode(TurnMode.SELECT_BLOCK_KIND);
					askForBlockKind = false;
				} else {

					if (actingPlayer.getPlayerAction() != null) {
						if (actingPlayer.getPlayerAction().isKickingDowned()) {
							actingPlayer.markSkillUsed(NamedProperties.canUseChainsawOnDownedOpponents);
						}

						if (actingPlayer.getPlayerAction().isPutrid()) {
							actingPlayer.markSkillUsed(NamedProperties.canUseVomitAfterBlock);
						}

					}

					game.setDefenderId(defender.getId());
					actingPlayer.setStrength(actingPlayer.getPlayer().getStrengthWithModifiers());

					if (publishDefender) {
						publishParameter(new StepParameter(StepParameterKey.BLOCK_DEFENDER_ID, defender.getId()));
					}
					PlayerState oldDefenderState = game.getFieldModel().getPlayerState(defender);
					publishParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, oldDefenderState));
					publishParameter(new StepParameter(StepParameterKey.DEFENDER_POSITION,
						game.getFieldModel().getPlayerCoordinate(game.getDefender())));
					publishParameter(new StepParameter(StepParameterKey.USING_STAB, fUsingStab));
					publishParameter(new StepParameter(StepParameterKey.USING_CHAINSAW, usingChainsaw));
					publishParameter(new StepParameter(StepParameterKey.USING_VOMIT, usingVomit));
					publishParameter(new StepParameter(StepParameterKey.USING_BREATHE_FIRE, usingBreatheFire));
					publishParameter(new StepParameter(StepParameterKey.USING_CHOMP, usingChomp));
					game.getFieldModel().setPlayerState(defender, oldDefenderState.changeBase(PlayerState.BLOCKED));
					if (actingPlayer.getPlayerAction() == PlayerAction.BLITZ_MOVE) {
						UtilServerSteps.changePlayerAction(this, actingPlayer.getPlayerId(), PlayerAction.BLITZ,
							actingPlayer.isJumping());
					}
					getResult().setNextAction(StepAction.NEXT_STEP);
				}
			}
		}
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.GOTO_LABEL_ON_END.addTo(jsonObject, fGotoLabelOnEnd);
		IServerJsonOption.BLOCK_DEFENDER_ID.addTo(jsonObject, fBlockDefenderId);
		IServerJsonOption.USING_STAB.addTo(jsonObject, fUsingStab);
		IServerJsonOption.USING_CHAINSAW.addTo(jsonObject, usingChainsaw);
		IServerJsonOption.MULTI_BLOCK_DEFENDER_ID.addTo(jsonObject, fMultiBlockDefenderId);
		IServerJsonOption.END_TURN.addTo(jsonObject, fEndTurn);
		IServerJsonOption.END_PLAYER_ACTION.addTo(jsonObject, fEndPlayerAction);
		IServerJsonOption.USING_VOMIT.addTo(jsonObject, usingVomit);
		IServerJsonOption.ASK_FOR_BLOCK_KIND.addTo(jsonObject, askForBlockKind);
		IServerJsonOption.PUBLISH_DEFENDER.addTo(jsonObject, publishDefender);
		IServerJsonOption.USING_BREATHE_FIRE.addTo(jsonObject, usingBreatheFire);
		IServerJsonOption.USING_CHOMP.addTo(jsonObject, usingChomp);
		return jsonObject;
	}

	@Override
	public StepInitBlocking initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		fGotoLabelOnEnd = IServerJsonOption.GOTO_LABEL_ON_END.getFrom(source, jsonObject);
		fBlockDefenderId = IServerJsonOption.BLOCK_DEFENDER_ID.getFrom(source, jsonObject);
		fUsingStab = IServerJsonOption.USING_STAB.getFrom(source, jsonObject);
		usingChainsaw = IServerJsonOption.USING_CHAINSAW.getFrom(source, jsonObject);
		fMultiBlockDefenderId = IServerJsonOption.MULTI_BLOCK_DEFENDER_ID.getFrom(source, jsonObject);
		fEndTurn = IServerJsonOption.END_TURN.getFrom(source, jsonObject);
		fEndPlayerAction = IServerJsonOption.END_PLAYER_ACTION.getFrom(source, jsonObject);
		usingVomit = IServerJsonOption.USING_VOMIT.getFrom(source, jsonObject);
		askForBlockKind = toPrimitive(IServerJsonOption.ASK_FOR_BLOCK_KIND.getFrom(source, jsonObject));
		publishDefender = toPrimitive(IServerJsonOption.PUBLISH_DEFENDER.getFrom(source, jsonObject));
		usingBreatheFire = toPrimitive(IServerJsonOption.USING_BREATHE_FIRE.getFrom(source, jsonObject));
		usingChomp = IServerJsonOption.USING_CHOMP.getFrom(source, jsonObject);
		return this;
	}

}
