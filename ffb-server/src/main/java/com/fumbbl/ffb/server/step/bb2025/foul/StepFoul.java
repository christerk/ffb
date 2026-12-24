package com.fumbbl.ffb.server.step.bb2025.foul;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SoundId;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.IJsonOption;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.report.ReportFoul;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeFoul;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeFoulForSpp;
import com.fumbbl.ffb.server.model.DropPlayerContextBuilder;
import com.fumbbl.ffb.server.model.InjuryTurnoverRule;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.server.util.UtilServerInjury;

/**
 * Step in foul sequence to handle the actual foul.
 * <p>
 * Sets stepParameter INJURY_RESULT for all steps on the stack.
 *
 * @author Kalimar
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class StepFoul extends AbstractStep {

	private boolean usingChainsaw;

	public StepFoul(GameState gameState) {
		super(gameState);
	}

	public StepId getId() {
		return StepId.FOUL;
	}

	@Override
	public void start() {
		super.start();
		executeStep();
	}

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand receivedCommand) {
		StepCommandStatus commandStatus = super.handleCommand(receivedCommand);
		if (commandStatus == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}
		return commandStatus;
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			if (parameter.getKey() == StepParameterKey.USING_CHAINSAW) {
				usingChainsaw = parameter.getValue() != null && (boolean) parameter.getValue();
				consume(parameter);
				return true;
			}
		}
		return false;
	}


	private void executeStep() {
		Game game = getGameState().getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		getResult().addReport(new ReportFoul(game.getDefenderId()));
		if (!actingPlayer.getPlayer().hasSkillProperty(NamedProperties.blocksLikeChainsaw)) {
			getResult().setSound(SoundId.FOUL);
		}
		UtilServerGame.syncGameModel(this);
		FieldCoordinate defenderCoordinate = game.getFieldModel().getPlayerCoordinate(game.getDefender());
		InjuryTypeServer<?> injuryTypeServer = getGameState().getPrayerState().hasFoulingFrenzy(game.getActingTeam())
			? new InjuryTypeFoulForSpp(usingChainsaw) : new InjuryTypeFoul(usingChainsaw);
		InjuryResult injuryResultDefender = UtilServerInjury.handleInjury(this, injuryTypeServer,
			actingPlayer.getPlayer(), game.getDefender(), defenderCoordinate, null, null, ApothecaryMode.DEFENDER);

		// a chainsaw turnover depends on the final armour result, decided once the injury chain is resolved
		publishParameter(new StepParameter(StepParameterKey.DROP_PLAYER_CONTEXT,
			DropPlayerContextBuilder.builder().injuryResult(injuryResultDefender).playerId(game.getDefenderId())
				.apothecaryMode(ApothecaryMode.DEFENDER).alreadyDropped(true)
				.injuryTurnoverRule(usingChainsaw ? InjuryTurnoverRule.ARMOUR_BREAK : InjuryTurnoverRule.FIXED).build()));
		getResult().setNextAction(StepAction.NEXT_STEP);
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IJsonOption.USING_CHAINSAW.addTo(jsonObject, usingChainsaw);
		return jsonObject;
	}

	@Override
	public StepFoul initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		usingChainsaw = IJsonOption.USING_CHAINSAW.getFrom(source, UtilJson.toJsonObject(jsonValue));
		return this;
	}

}
