package com.fumbbl.ffb.server.step.bb2025.shared;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.net.NetCommandId;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeServer;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeBlock;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeBlockProneForSpp;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeBlockStunnedForSpp;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeSabotaged;
import com.fumbbl.ffb.server.injury.injuryType.bb2025.InjuryTypeSaboteur;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeBlockProne;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeBlockStunned;
import com.fumbbl.ffb.server.injury.injuryType.common.InjuryTypeDropGFI;
import com.fumbbl.ffb.server.model.DropPlayerContext;
import com.fumbbl.ffb.server.model.SteadyFootingContext;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStep;
import com.fumbbl.ffb.server.step.DeferredCommand;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.bb2025.command.DropPlayerCommand;
import com.fumbbl.ffb.server.util.UtilServerInjury;
import com.fumbbl.ffb.util.UtilCards;

import java.util.ArrayList;
import java.util.List;

/**
 * Step in block sequence to drop falling players and handle the skill
 * PILING_ON.
 * <p>
 * Expects stepParameter OLD_DEFENDER_STATE to be set by a preceding step.
 * <p>
 * Sets stepParameter CATCH_SCATTER_THROWIN_MODE for all steps on the stack.
 * Sets stepParameter INJURY_RESULT for all steps on the stack. Sets
 * stepParameter USING_PILING_ON for all steps on the stack.
 *
 * @author Kalimar
 */
@RulesCollection(RulesCollection.Rules.BB2025)
public class StepDropFallingPlayers extends AbstractStep {

	public static class StepState {
		public InjuryResult injuryResultDefender;
		public PlayerState oldDefenderState;
		public boolean saboteurTriggeredAttacker;
		public Boolean usingSaboteurAttacker;
		public boolean saboteurTriggeredDefender;
		public Boolean usingSaboteurDefender;
		public boolean ballKnockedLoose;
	}

	private final StepState state;

	public StepDropFallingPlayers(GameState pGameState) {
		super(pGameState);

		state = new StepState();
	}

	public StepId getId() {
		return StepId.DROP_FALLING_PLAYERS;
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			switch (parameter.getKey()) {
				case OLD_DEFENDER_STATE:
					state.oldDefenderState = (PlayerState) parameter.getValue();
					return true;
				case BALL_KNOCKED_LOSE:
					// not consumed, Steady Footing still needs it
					state.ballKnockedLoose = toPrimitive((Boolean) parameter.getValue());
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

	@Override
	public StepCommandStatus handleCommand(ReceivedCommand pReceivedCommand) {
		StepCommandStatus commandStatus = super.handleCommand(pReceivedCommand);
		if (commandStatus == StepCommandStatus.UNHANDLED_COMMAND &&
			pReceivedCommand.getId() == NetCommandId.CLIENT_USE_SKILL) {
			commandStatus = handleSkillCommand((ClientCommandUseSkill) pReceivedCommand.getCommand(),
				pReceivedCommand.getSession(), state);
		}
		if (commandStatus == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}
		return commandStatus;
	}

	private void executeStep() {

		if (getGameState().executeStepHooks(this, state)) {
			return; // dialog is up, wait for client response
		}
		
		Game game = getGameState().getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		PlayerState defenderState = game.getFieldModel().getPlayerState(game.getDefender());
		FieldCoordinate defenderCoordinate = game.getFieldModel().getPlayerCoordinate(game.getDefender());
		PlayerState attackerState = game.getFieldModel().getPlayerState(actingPlayer.getPlayer());
		FieldCoordinate attackerCoordinate = game.getFieldModel().getPlayerCoordinate(actingPlayer.getPlayer());
		// a failed rush into an occupied square does not prevent the block, so the attacker only falls over now
		// unless they already went down due to the block itself
		boolean fallsFromRush = actingPlayer.isFellFromRush() && (attackerState != null) && (attackerCoordinate != null)
			&& (attackerState.getBase() != PlayerState.FALLING) && !attackerState.isProneOrStunned();
		if (fallsFromRush) {
			attackerState = attackerState.changeBase(PlayerState.FALLING);
			game.getFieldModel().setPlayerState(actingPlayer.getPlayer(), attackerState);
		}
		if ((attackerState != null) && (attackerState.getBase() == PlayerState.FALLING) && attackerState.isRooted()) {
			attackerState = attackerState.changeRooted(false);
		}
		if ((defenderState != null) && (defenderState.getBase() == PlayerState.FALLING) && defenderState.isRooted()) {
			defenderState = defenderState.changeRooted(false);
		}
		if ((defenderState != null) && (defenderState.getBase() == PlayerState.HIT_ON_GROUND)) {
			defenderState = defenderState.changeBase(PlayerState.FALLING);
		}
		if (((defenderState != null) && (defenderState.getBase() == PlayerState.FALLING) && (defenderCoordinate != null))) {

			InjuryTypeServer<?> injuryType = new InjuryTypeBlock(InjuryTypeBlock.Mode.REGULAR, false);

			if (state.oldDefenderState != null) {
				Player<?> attacker = game.getActingPlayer().getPlayer();
				// Ball and Chain + Violent Innovator
				boolean grantsSpp = UtilCards.hasSkillWithProperty(attacker, NamedProperties.movesRandomly)
					&& UtilCards.hasSkillWithProperty(attacker, NamedProperties.grantsSppFromSpecialActionsCas)
					&& game.getDefender().getTeam() != attacker.getTeam();
				if (state.oldDefenderState.isStunned()) {
					injuryType = (grantsSpp)	? new InjuryTypeBlockStunnedForSpp() : new InjuryTypeBlockStunned();
				} else if (state.oldDefenderState.isProneOrStunned()) {
					injuryType = (grantsSpp)	? new InjuryTypeBlockProneForSpp() : new InjuryTypeBlockProne();
				}
			}
			if (state.saboteurTriggeredDefender) {
				injuryType = new InjuryTypeSaboteur();
			} else if (state.saboteurTriggeredAttacker) {
				injuryType = new InjuryTypeSabotaged();
			}
			if (state.injuryResultDefender == null) {
				state.injuryResultDefender =
					UtilServerInjury.handleInjury(this, injuryType, actingPlayer.getPlayer(), game.getDefender(),
						defenderCoordinate, null, null, ApothecaryMode.DEFENDER);
			}

		}
		// end turn if dropping a player of your own team
		boolean droppedOwnTeam = ((defenderState != null) && (defenderState.getBase() == PlayerState.FALLING) &&
			(game.getDefender().getTeam() == actingPlayer.getPlayer().getTeam()) && (state.oldDefenderState != null) &&
			!state.oldDefenderState.isProneOrStunned());

		if (state.injuryResultDefender != null) {
			DropPlayerContext dropPlayerContext =
				// ball stripped during pushback bounces like on a regular push, so Safe Pair of Hands does not apply
				new DropPlayerContext(state.injuryResultDefender, droppedOwnTeam, !state.ballKnockedLoose, null, game.getDefenderId(),
					ApothecaryMode.DEFENDER, false);

			if (state.saboteurTriggeredDefender) {
				// bypass Steady Footing
				publishParameter(StepParameter.from(StepParameterKey.DROP_PLAYER_CONTEXT, dropPlayerContext));
				publishParameter(StepParameter.from(StepParameterKey.INJURY_RESULT, state.injuryResultDefender));
			} else {
				publishParameter(StepParameter.from(StepParameterKey.STEADY_FOOTING_CONTEXT, new SteadyFootingContext(dropPlayerContext)));
			}

		} else if (droppedOwnTeam && !state.saboteurTriggeredDefender && !state.saboteurTriggeredAttacker) {
			publishParameter(new StepParameter(StepParameterKey.END_TURN, true));
		}

		List<DeferredCommand> deferredCommands = new ArrayList<>();

		if ((attackerState != null) && (attackerState.getBase() == PlayerState.FALLING) && (attackerCoordinate != null)) {
			if (!(state.saboteurTriggeredDefender || state.saboteurTriggeredAttacker)) {
				publishParameter(new StepParameter(StepParameterKey.END_TURN, true));
			}
			InjuryResult injuryResultAttacker;
			if (fallsFromRush) {
				injuryResultAttacker =
					UtilServerInjury.handleInjury(this, new InjuryTypeDropGFI(), game.getDefender(), actingPlayer.getPlayer(),
						attackerCoordinate, null, null, ApothecaryMode.ATTACKER);
			} else {
				deferredCommands.add(new DropPlayerCommand(actingPlayer.getPlayer().getId(), ApothecaryMode.ATTACKER, true));
				InjuryTypeServer<?> injuryType = new InjuryTypeBlock(InjuryTypeBlock.Mode.REGULAR, false);
				if (state.saboteurTriggeredAttacker) {
					injuryType = new InjuryTypeSaboteur();
				} else if (state.saboteurTriggeredDefender) {
					injuryType = new InjuryTypeSabotaged();
				}
				injuryResultAttacker = UtilServerInjury.handleInjury(this, injuryType, game.getDefender(),
					actingPlayer.getPlayer(), attackerCoordinate, null, null, ApothecaryMode.ATTACKER);
			}

			if (state.saboteurTriggeredAttacker) {
				DropPlayerContext dropPlayerContext =
					new DropPlayerContext(injuryResultAttacker, false, false, null, actingPlayer.getPlayerId(),
						ApothecaryMode.ATTACKER, false);
				publishParameter(StepParameter.from(StepParameterKey.DROP_PLAYER_CONTEXT,dropPlayerContext));
				publishParameter(StepParameter.from(StepParameterKey.INJURY_RESULT, injuryResultAttacker));
			} else {
				DropPlayerContext dropPlayerContext =
					new DropPlayerContext(injuryResultAttacker, actingPlayer.getPlayerId(), ApothecaryMode.ATTACKER, true);
				publishParameter(new StepParameter(StepParameterKey.STEADY_FOOTING_CONTEXT,
					new SteadyFootingContext(dropPlayerContext, deferredCommands)));
			}
		}
		getResult().setNextAction(StepAction.NEXT_STEP);
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		if (state.injuryResultDefender != null) {
			IServerJsonOption.INJURY_RESULT_DEFENDER.addTo(jsonObject, state.injuryResultDefender.toJsonValue());
		}
		IServerJsonOption.OLD_DEFENDER_STATE.addTo(jsonObject, state.oldDefenderState);
		IServerJsonOption.SABOTEUR_TRIGGERED_DEFENDER.addTo(jsonObject, state.saboteurTriggeredDefender);
		IServerJsonOption.USING_SABOTEUR_DEFENDER.addTo(jsonObject, state.usingSaboteurDefender);
		IServerJsonOption.SABOTEUR_TRIGGERED_ATTACKER.addTo(jsonObject, state.saboteurTriggeredAttacker);
		IServerJsonOption.USING_SABOTEUR_ATTACKER.addTo(jsonObject, state.usingSaboteurAttacker);
		IServerJsonOption.BALL_KNOCKED_LOOSE.addTo(jsonObject, state.ballKnockedLoose);
		return jsonObject;
	}

	@Override
	public StepDropFallingPlayers initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		state.injuryResultDefender = null;
		JsonObject injuryResultDefenderObject = IServerJsonOption.INJURY_RESULT_DEFENDER.getFrom(source, jsonObject);
		if (injuryResultDefenderObject != null) {
			state.injuryResultDefender = new InjuryResult().initFrom(source, injuryResultDefenderObject);
		}
		state.oldDefenderState = IServerJsonOption.OLD_DEFENDER_STATE.getFrom(source, jsonObject);
		state.saboteurTriggeredDefender = IServerJsonOption.SABOTEUR_TRIGGERED_DEFENDER.getFrom(source, jsonObject);
		state.usingSaboteurDefender = IServerJsonOption.USING_SABOTEUR_DEFENDER.getFrom(source, jsonObject);
		state.saboteurTriggeredAttacker = IServerJsonOption.SABOTEUR_TRIGGERED_ATTACKER.getFrom(source, jsonObject);
		state.usingSaboteurAttacker = IServerJsonOption.USING_SABOTEUR_ATTACKER.getFrom(source, jsonObject);
		state.ballKnockedLoose = toPrimitive(IServerJsonOption.BALL_KNOCKED_LOOSE.getFrom(source, jsonObject));
		return this;
	}

}
