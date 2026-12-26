package com.fumbbl.ffb.server.step.bb2025.command;

import com.eclipsesource.json.JsonObject;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.step.DeferredCommand;
import com.fumbbl.ffb.server.step.DeferredCommandId;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;

/**
 * Quick Bite broke the armour of the catcher: the biter takes the ball. Run on the final result of the injury, before
 * the catcher is dropped.
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class QuickBiteBallCommand extends DeferredCommand {

	private String biterId;

	@SuppressWarnings("unused")
	public QuickBiteBallCommand() {
		// for json deserialization
	}

	public QuickBiteBallCommand(String biterId) {
		this.biterId = biterId;
	}

	@Override
	public void execute(IStep step) {
		Game game = step.getGameState().getGame();
		Player<?> biter = game.getPlayerById(biterId);
		game.getFieldModel().setBallCoordinate(game.getFieldModel().getPlayerCoordinate(biter));
		FieldCoordinateBounds bounds = game.isHomePlaying() ? FieldCoordinateBounds.HALF_AWAY : FieldCoordinateBounds.HALF_HOME;
		if (game.getTurnMode() == TurnMode.KICKOFF && !bounds.isInBounds(game.getFieldModel().getBallCoordinate())) {
			step.publishParameter(new StepParameter(StepParameterKey.TOUCHBACK, true));
		} else {
			step.publishParameter(StepParameter.from(StepParameterKey.PLAYER_ID, biterId));
			if (biter.getTeam() == game.getActingTeam()) {
				// prevents the turnover of passes and hand-offs only
				step.publishParameter(StepParameter.from(StepParameterKey.REVERT_END_TURN, true));
			}
		}
	}

	@Override
	public DeferredCommandId getId() {
		return DeferredCommandId.QUICK_BITE_BALL;
	}

	@Override
	protected QuickBiteBallCommand initChildMember(IFactorySource source, JsonObject jsonObject) {
		biterId = IServerJsonOption.PLAYER_ID.getFrom(source, jsonObject);
		return this;
	}

	@Override
	protected JsonObject addChildMember(JsonObject jsonObject) {
		IServerJsonOption.PLAYER_ID.addTo(jsonObject, biterId);
		return jsonObject;
	}
}
