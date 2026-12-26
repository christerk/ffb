package com.fumbbl.ffb.server.step.bb2025.block;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepException;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.action.block.UtilBlockSequence;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.UtilCards;

/**
 * Step in the block sequence to handle skill BALL_AND_CHAIN.
 * <p>
 * Needs to be initialized with stepParameter GOTO_LABEL_ON_PUSHBACK.
 * <p>
 * Expects stepParameter OLD_DEFENDER_STATE to be set by a preceding step.
 * <p>
 * A failed rush does not prevent the block, the player falls over once the block has been resolved
 * (see StepDropFallingPlayers).
 * <p>
 * Sets stepParameter CATCH_SCATTER_THROW_IN_MODE for all steps on the stack.
 * Sets stepParameter STARTING_PUSHBACK_SQUARE for all steps on the stack.
 *
 * @author Kalimar
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class StepBlockBallAndChain extends AbstractStep {

	private String gotoLabelOnPushback;
	private PlayerState oldDefenderState;
	private boolean endTurn;

	public StepBlockBallAndChain(GameState gameState) {
		super(gameState);
	}

	public StepId getId() {
		return StepId.BLOCK_BALL_AND_CHAIN;
	}

	@Override
	public void init(StepParameterSet parameterSet) {
		if (parameterSet != null) {
			for (StepParameter parameter : parameterSet.values()) {
				// mandatory
				if (parameter.getKey() == StepParameterKey.GOTO_LABEL_ON_PUSHBACK) {
					gotoLabelOnPushback = (String) parameter.getValue();
				}
			}
		}
		if (!StringTool.isProvided(gotoLabelOnPushback)) {
			throw new StepException("StepParameter " + StepParameterKey.GOTO_LABEL_ON_PUSHBACK + " is not initialized.");
		}
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			switch (parameter.getKey()) {
				case OLD_DEFENDER_STATE:
					oldDefenderState = (PlayerState) parameter.getValue();
					return true;
				case END_TURN:
					endTurn = parameter.getValue() != null && (boolean) parameter.getValue();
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

	private void executeStep() {
		Game game = getGameState().getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (!endTurn) {
			// the rush succeeded or the fall was avoided, so the player must not fall over after the block
			actingPlayer.setFellFromRush(false);
		}
		if (UtilCards.hasSkillWithProperty(actingPlayer.getPlayer(), NamedProperties.movesRandomly) && (oldDefenderState != null)
			&& oldDefenderState.isProneOrStunned()) {
			publishParameters(UtilBlockSequence.initPushback(this));
			game.getFieldModel().setPlayerState(game.getDefender(), oldDefenderState.changeBase(PlayerState.HIT_ON_GROUND));
			getResult().setNextAction(StepAction.GOTO_LABEL, gotoLabelOnPushback);
		} else {
			getResult().setNextAction(StepAction.NEXT_STEP);
		}
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.GOTO_LABEL_ON_PUSHBACK.addTo(jsonObject, gotoLabelOnPushback);
		IServerJsonOption.OLD_DEFENDER_STATE.addTo(jsonObject, oldDefenderState);
		IServerJsonOption.END_TURN.addTo(jsonObject, endTurn);
		return jsonObject;
	}

	@Override
	public StepBlockBallAndChain initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		gotoLabelOnPushback = IServerJsonOption.GOTO_LABEL_ON_PUSHBACK.getFrom(source, jsonObject);
		oldDefenderState = IServerJsonOption.OLD_DEFENDER_STATE.getFrom(source, jsonObject);
		endTurn = toPrimitive(IServerJsonOption.END_TURN.getFrom(source, jsonObject));
		return this;
	}

}