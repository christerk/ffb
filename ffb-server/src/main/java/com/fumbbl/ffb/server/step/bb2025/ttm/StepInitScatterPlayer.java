package com.fumbbl.ffb.server.step.bb2025.ttm;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.ApothecaryMode;
import com.fumbbl.ffb.Direction;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.MoveSquare;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.ReRolledActions;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.mechanics.PassResult;
import com.fumbbl.ffb.mechanics.bb2025.SppMechanic;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Animation;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.NetCommandId;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.GameOptionInt;
import com.fumbbl.ffb.report.ReportScatterPlayer;
import com.fumbbl.ffb.report.ReportSkillUse;
import com.fumbbl.ffb.report.bb2025.ReportSwoopPlayer;
import com.fumbbl.ffb.report.mixed.ReportPlayerEvent;
import com.fumbbl.ffb.server.DiceInterpreter;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerJsonOption;
import com.fumbbl.ffb.server.InjuryResult;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeCrowdPush;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeTTMHitPlayer;
import com.fumbbl.ffb.server.injury.injuryType.InjuryTypeTTMHitPlayerForSpp;
import com.fumbbl.ffb.server.model.DropPlayerContext;
import com.fumbbl.ffb.server.model.SteadyFootingContext;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.AbstractStepWithReRoll;
import com.fumbbl.ffb.server.step.DeferredCommand;
import com.fumbbl.ffb.server.step.StepAction;
import com.fumbbl.ffb.server.step.StepCommandStatus;
import com.fumbbl.ffb.server.step.StepException;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.server.step.StepParameter;
import com.fumbbl.ffb.server.step.StepParameterKey;
import com.fumbbl.ffb.server.step.StepParameterSet;
import com.fumbbl.ffb.server.step.UtilServerSteps;
import com.fumbbl.ffb.server.step.action.ttm.UtilThrowTeamMateSequence;
import com.fumbbl.ffb.server.step.bb2025.command.HitPlayerTurnOverCommand;
import com.fumbbl.ffb.server.step.mixed.ttm.TtmToCrowdHandler;
import com.fumbbl.ffb.server.util.OfferedSkillService;
import com.fumbbl.ffb.server.util.UtilServerCatchScatterThrowIn;
import com.fumbbl.ffb.server.util.UtilServerDialog;
import com.fumbbl.ffb.server.util.UtilServerGame;
import com.fumbbl.ffb.server.util.UtilServerInjury;
import com.fumbbl.ffb.server.util.UtilServerReRoll;
import com.fumbbl.ffb.util.UtilCards;

import java.util.ArrayList;
import java.util.List;

/**
 * Step in ttm sequence to scatter the thrown player.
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
public final class StepInitScatterPlayer extends AbstractStepWithReRoll {

	private static final int THROW_SCATTERS = 3;
	private static final int REDUCED_THROW_SCATTERS = 2;

	private String thrownPlayerId;
	private PlayerState thrownPlayerState, oldPlayerState;
	private FieldCoordinate thrownPlayerCoordinate;
	private boolean thrownPlayerHasBall, throwScatter, isKickedPlayer, usingSwoop, isCarriedPlayer;
	private Direction swoopDirection;
	private UtilThrowTeamMateSequence.ScatterResult scatterResult;
	private PassResult passResult;
	// number of throw scatters that are final, i.e. can not be re-rolled anymore
	private int scatterCount;
	// squares of the current throw scatter, the end coordinate is only set while the roll is not final yet
	private FieldCoordinate scatterStartCoordinate, scatterEndCoordinate;
	private boolean reRollingScatter, scatterReRollDeclined;
	// tells if the scatters of a superb throw are reduced, null as long as the coach has not decided
	private Boolean usingBullseye;

	public StepInitScatterPlayer(GameState pGameState) {
		super(pGameState);
	}

	public StepId getId() {
		return StepId.INIT_SCATTER_PLAYER;
	}

	@Override
	public void init(StepParameterSet pParameterSet) {
		if (pParameterSet != null) {
			for (StepParameter parameter : pParameterSet.values()) {
				switch (parameter.getKey()) {
					// mandatory
					case KICKED_PLAYER_ID:
					case THROWN_PLAYER_ID:
						thrownPlayerId = (String) parameter.getValue();
						break;
					// mandatory
					case KICKED_PLAYER_HAS_BALL:
					case THROWN_PLAYER_HAS_BALL:
						thrownPlayerHasBall = parameter.getValue() != null && (Boolean) parameter.getValue();
						break;
					// mandatory
					case KICKED_PLAYER_COORDINATE:
					case THROWN_PLAYER_COORDINATE:
						thrownPlayerCoordinate = (FieldCoordinate) parameter.getValue();
						break;
					// mandatory
					case KICKED_PLAYER_STATE:
					case THROWN_PLAYER_STATE:
						thrownPlayerState = (PlayerState) parameter.getValue();
						break;
					// mandatory
					case THROW_SCATTER:
						throwScatter = parameter.getValue() != null && (Boolean) parameter.getValue();
						break;
					case IS_KICKED_PLAYER:
						isKickedPlayer = parameter.getValue() != null && (Boolean) parameter.getValue();
						break;
					case DIRECTION:
						swoopDirection = (Direction) parameter.getValue();
						break;
					case USING_SWOOP:
						usingSwoop = parameter.getValue() != null && (Boolean) parameter.getValue();
						break;
					case IS_CARRIED_PLAYER:
						isCarriedPlayer = parameter.getValue() != null && (Boolean) parameter.getValue();
						break;
					default:
						break;
				}
			}
		}
		if (thrownPlayerState == null) {
			throw new StepException("StepParameter " + StepParameterKey.THROWN_PLAYER_STATE + " is not initialized.");
		}
		if (thrownPlayerId == null) {
			throw new StepException("StepParameter " + StepParameterKey.THROWN_PLAYER_ID + " is not initialized.");
		}
		if (thrownPlayerCoordinate == null) {
			throw new StepException("StepParameter " + StepParameterKey.THROWN_PLAYER_COORDINATE + " is not initialized.");
		}
	}

	@Override
	public boolean setParameter(StepParameter parameter) {
		if ((parameter != null) && !super.setParameter(parameter)) {
			switch (parameter.getKey()) {
				case IS_KICKED_PLAYER:
					isKickedPlayer = parameter.getValue() != null && (Boolean) parameter.getValue();
					return true;
				case DIRECTION:
					swoopDirection = (Direction) parameter.getValue();
					return true;
				case PASS_RESULT:
					passResult = (PassResult) parameter.getValue();
					return true;
				case USING_BULLSEYE:
					usingBullseye = (Boolean) parameter.getValue();
					return true;
				case USING_SWOOP:
					usingSwoop = parameter.getValue() != null && (Boolean) parameter.getValue();
					return true;
				case OLD_DEFENDER_STATE:
					oldPlayerState = (PlayerState) parameter.getValue();
					return true;
				case IS_CARRIED_PLAYER:
					isCarriedPlayer = parameter.getValue() != null && (Boolean) parameter.getValue();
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
		if (commandStatus == StepCommandStatus.UNHANDLED_COMMAND
			&& pReceivedCommand.getId() == NetCommandId.CLIENT_USE_SKILL) {
			commandStatus = handleBullseye(pReceivedCommand);
		}
		if (commandStatus == StepCommandStatus.EXECUTE_STEP) {
			executeStep();
		}
		return commandStatus;
	}

	private StepCommandStatus handleBullseye(ReceivedCommand receivedCommand) {
		ClientCommandUseSkill command = (ClientCommandUseSkill) receivedCommand.getCommand();
		Game game = getGameState().getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		Skill skill = command.getSkill();
		OfferedSkillService offeredSkillService = new OfferedSkillService();

		if (!offeredSkillService.isOffered(game, skill)
			|| !offeredSkillService.hasUnused(game, actingPlayer.getPlayer(), skill)
			|| !UtilServerSteps.checkCommandIsFromCurrentPlayer(getGameState(), receivedCommand)) {
			return StepCommandStatus.UNHANDLED_COMMAND;
		}

		if (scatterEndCoordinate == null && isScatterReductionUndecided()) {
			UtilServerDialog.hideDialog(getGameState());
			// the skill is not marked as used as the re-roll is still available
			usingBullseye = command.isSkillUsed();
			getResult().addReport(new ReportSkillUse(actingPlayer.getPlayerId(), skill, usingBullseye,
				SkillUse.REDUCE_TTM_SCATTER));
			return StepCommandStatus.EXECUTE_STEP;
		}

		if (scatterEndCoordinate == null || !skill.hasSkillProperty(NamedProperties.canReRollTtmScatter)) {
			return StepCommandStatus.UNHANDLED_COMMAND;
		}

		UtilServerDialog.hideDialog(getGameState());
		reRollingScatter = command.isSkillUsed();
		if (reRollingScatter) {
			actingPlayer.markSkillUsed(skill);
		} else if (command.isNeverUse()) {
			scatterReRollDeclined = true;
		}
		getResult().addReport(new ReportSkillUse(actingPlayer.getPlayerId(), skill, reRollingScatter,
			SkillUse.RE_ROLL_DIRECTION));
		return StepCommandStatus.EXECUTE_STEP;
	}

	private void executeStep() {
		Game game = getGameState().getGame();
		Player<?> thrownPlayer = game.getPlayerById(thrownPlayerId);
		boolean swooping = swoopDirection != null && usingSwoop;

		if (!swooping && thrownPlayerState != null && thrownPlayerState.getBase() == PlayerState.PICKED_UP) {
			thrownPlayerState = thrownPlayerState.changeBase(PlayerState.IN_THE_AIR);
			game.getFieldModel().setPlayerState(thrownPlayer, thrownPlayerState);
		}

		if ((thrownPlayer == null) || (thrownPlayerCoordinate == null)) {
			getResult().setNextAction(StepAction.NEXT_STEP);
			return;
		}

		FieldCoordinate startCoordinate = thrownPlayerCoordinate;
		if (throwScatter) {
			game.getFieldModel().setRangeRuler(null);
			game.getFieldModel().clearMoveSquares();
			startCoordinate = game.getPassCoordinate();
		}

		if (swooping) {
			boolean doRoll = getReRolledAction() != ReRolledActions.SWOOP_DISTANCE ||
				(getReRollSource() != null && UtilServerReRoll.useReRoll(this, getReRollSource(), thrownPlayer));

			if (doRoll) {
				GameOptionInt distance =
					(GameOptionInt) getGameState().getGame().getOptions().getOptionWithDefault(GameOptionId.SWOOP_DISTANCE);
				scatterResult = swoop(startCoordinate, swoopDirection, distance.getValue());

				game.getFieldModel().clearMoveSquares();
				if (scatterResult.isInBounds()) {
					game.getFieldModel().add(new MoveSquare(scatterResult.getLastValidCoordinate(), 0, 0));
				}

				if (distance.getValue() == 0 && getReRolledAction() == null &&
					UtilServerReRoll.askForReRollIfAvailable(getGameState(), thrownPlayer, ReRolledActions.SWOOP_DISTANCE, 0,
						false)) {
					getResult().setNextAction(StepAction.CONTINUE);
					return;
				}
			}
			thrownPlayerState = thrownPlayerState.changeBase(PlayerState.IN_THE_AIR);
			game.getFieldModel().setPlayerState(thrownPlayer, thrownPlayerState);
		} else if (throwScatter) {
			scatterResult = scatterThrownPlayer();
			if (scatterResult == null) {
				getResult().setNextAction(StepAction.CONTINUE);
				return;
			}
		} else {
			scatterResult = UtilThrowTeamMateSequence.scatterPlayer(this, startCoordinate, false);
		}
		FieldCoordinate endCoordinate = scatterResult.getLastValidCoordinate();
		// send animation before sending player coordinate and state change (otherwise
		// thrown player will be displayed in landing square first)
		getResult()
			.setAnimation(
				new Animation(swoopDirection != null ? startCoordinate : thrownPlayerCoordinate, endCoordinate, thrownPlayerId,
					thrownPlayerHasBall));


		UtilServerGame.syncGameModel(this);
		if (scatterResult.isInBounds()) {
			handleLanding(thrownPlayer, endCoordinate);
		} else {
			new TtmToCrowdHandler().handle(game, this, thrownPlayer, endCoordinate, thrownPlayerHasBall,
				new InjuryTypeCrowdPush());
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_ID, thrownPlayerId));
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_STATE, thrownPlayerState));
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_HAS_BALL, thrownPlayerHasBall));
			publishParameter(new StepParameter(StepParameterKey.IS_KICKED_PLAYER, isKickedPlayer));
			getResult().setNextAction(StepAction.NEXT_STEP);
		}

	}

	/**
	 * Scatters the thrown player from the target square. Reducing the scatters of a superb throw has to be decided before
	 * the first scatter and re-rolling a scatter before the next one is rolled, so the method is called again for each
	 * decision and continues where it stopped.
	 *
	 * @return the result of all scatters or null if the coach has to make a decision
	 */
	private UtilThrowTeamMateSequence.ScatterResult scatterThrownPlayer() {
		Game game = getGameState().getGame();
		if (scatterStartCoordinate == null) {
			scatterStartCoordinate = game.getPassCoordinate();
		}

		if (isScatterReductionUndecided()) {
			offerScatterReduction();
			return null;
		}

		FieldCoordinate reportStartCoordinate = scatterStartCoordinate;
		FieldCoordinate reportEndCoordinate = null;
		List<Integer> rolls = new ArrayList<>();
		List<Direction> directions = new ArrayList<>();
		boolean inBounds = true;

		while (inBounds && scatterCount < findThrowScatters()) {
			boolean decided = scatterEndCoordinate != null;
			if (!decided || reRollingScatter) {
				reRollingScatter = false;
				int roll = getGameState().getDiceRoller().rollScatterDirection();
				Direction direction = DiceInterpreter.getInstance().interpretScatterDirectionRoll(game, roll);
				scatterEndCoordinate =
					UtilServerCatchScatterThrowIn.findScatterCoordinate(scatterStartCoordinate, direction, 1);
				rolls.add(roll);
				directions.add(direction);
				reportEndCoordinate = scatterEndCoordinate;
			} else {
				// this roll was already reported when the re-roll was offered
				reportStartCoordinate = scatterEndCoordinate;
			}

			if (!decided && isScatterReRollAvailable()) {
				reportThrowScatter(reportStartCoordinate, reportEndCoordinate, directions, rolls);
				offerScatterReRoll();
				return null;
			}

			inBounds = FieldCoordinateBounds.FIELD.isInBounds(scatterEndCoordinate);
			if (inBounds) {
				scatterStartCoordinate = scatterEndCoordinate;
			}
			scatterEndCoordinate = null;
			scatterCount++;
		}

		reportThrowScatter(reportStartCoordinate, reportEndCoordinate, directions, rolls);
		return new UtilThrowTeamMateSequence.ScatterResult(scatterStartCoordinate, inBounds);
	}

	private int findThrowScatters() {
		return toPrimitive(usingBullseye) ? REDUCED_THROW_SCATTERS : THROW_SCATTERS;
	}

	private boolean isScatterReductionUndecided() {
		Player<?> thrower = getGameState().getGame().getActingPlayer().getPlayer();
		return usingBullseye == null && passResult == PassResult.ACCURATE
			&& thrower.hasSkillProperty(NamedProperties.reducesTtmScatterOnSuperbThrow);
	}

	private void offerScatterReduction() {
		Game game = getGameState().getGame();
		Player<?> thrower = game.getActingPlayer().getPlayer();
		game.getFieldModel().add(new MoveSquare(scatterStartCoordinate, 0, 0));
		UtilServerDialog.showDialog(getGameState(), new DialogSkillUseParameter(thrower.getId(),
			thrower.getSkillWithProperty(NamedProperties.reducesTtmScatterOnSuperbThrow), 0, SkillUse.REDUCE_TTM_SCATTER),
			false);
	}

	private boolean isScatterReRollAvailable() {
		return !scatterReRollDeclined && UtilCards.hasUnusedSkillWithProperty(getGameState().getGame().getActingPlayer(),
			NamedProperties.canReRollTtmScatter);
	}

	private void offerScatterReRoll() {
		Game game = getGameState().getGame();
		Player<?> thrower = game.getActingPlayer().getPlayer();
		List<String> messages = new ArrayList<>();
		messages.add("This is scatter " + (scatterCount + 1) + " of " + findThrowScatters() + ".");
		if (FieldCoordinateBounds.FIELD.isInBounds(scatterEndCoordinate)) {
			game.getFieldModel().add(new MoveSquare(scatterEndCoordinate, 0, 0));
		} else {
			messages.add("The player would land out of bounds!");
		}
		UtilServerDialog.showDialog(getGameState(), new DialogSkillUseParameter(thrower.getId(),
			thrower.getSkillWithProperty(NamedProperties.canReRollTtmScatter), 0, null, null, null, true,
			SkillUse.RE_ROLL_DIRECTION, messages, scatterStartCoordinate), false);
	}

	private void reportThrowScatter(FieldCoordinate startCoordinate, FieldCoordinate endCoordinate,
		List<Direction> directions, List<Integer> rolls) {
		if (!rolls.isEmpty()) {
			getResult().addReport(new ReportScatterPlayer(startCoordinate, endCoordinate,
				directions.toArray(new Direction[0]), rolls.stream().mapToInt(Integer::intValue).toArray(), true));
		}
	}

	private UtilThrowTeamMateSequence.ScatterResult swoop(FieldCoordinate throwerCoordinate, Direction direction,
		int distanceOption) {

		int distanceRoll = distanceOption == 0 ? getGameState().getDiceRoller().rollDice(6) : distanceOption;
		FieldCoordinate coordinateEnd =
			UtilServerCatchScatterThrowIn.findScatterCoordinate(throwerCoordinate, direction, distanceRoll);
		FieldCoordinate lastValidCoordinate = coordinateEnd;
		int validDistance = distanceRoll;
		while (!FieldCoordinateBounds.FIELD.isInBounds(lastValidCoordinate) && validDistance > 0) {
			validDistance--;
			lastValidCoordinate =
				UtilServerCatchScatterThrowIn.findScatterCoordinate(throwerCoordinate, direction, validDistance);
		}
		publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_COORDINATE, lastValidCoordinate));

		boolean inBounds = FieldCoordinateBounds.FIELD.isInBounds(coordinateEnd);
		getResult().addReport(new ReportSwoopPlayer(throwerCoordinate, coordinateEnd, direction, distanceRoll, !inBounds));

		return new UtilThrowTeamMateSequence.ScatterResult(lastValidCoordinate, inBounds);

	}

	private void handleLanding(Player<?> thrownPlayer, FieldCoordinate endCoordinate) {
		Game game = getGameState().getGame();

		Player<?> playerLandedUpon = game.getFieldModel().getPlayer(endCoordinate);
		if (playerLandedUpon != null && playerLandedUpon.getId().equals(thrownPlayerId)) {
			playerLandedUpon = null;
		}

		if (playerLandedUpon != null) {
			publishParameter(new StepParameter(StepParameterKey.DROP_THROWN_PLAYER, true));
			Player<?> thrower = game.getActingPlayer().getPlayer();
			boolean vsOpponent = thrownPlayer.getTeam() != playerLandedUpon.getTeam();
			boolean lethalSpp = !isCarriedPlayer &&
				thrownPlayer.hasUsableSkillProperty(NamedProperties.grantsSppWhenHittingOpponentOnTtm, oldPlayerState);
			boolean violentSpp =
				isKickedPlayer && UtilCards.hasSkillWithProperty(thrower, NamedProperties.grantsSppFromSpecialActionsCas);
			InjuryResult injuryResultHitPlayer;

			if (vsOpponent && (lethalSpp || violentSpp)) {
				Player<?> attacker = lethalSpp ? thrownPlayer : thrower;
				injuryResultHitPlayer = UtilServerInjury.handleInjury(
					this, new InjuryTypeTTMHitPlayerForSpp(), attacker,
					playerLandedUpon, endCoordinate, null, null, ApothecaryMode.HIT_PLAYER);

				if (lethalSpp && violentSpp && injuryResultHitPlayer.injuryContext().isCasualty()) {
					SppMechanic spp = game.getMechanic(Mechanic.Type.SPP);
					spp.addCasualty(getGameState().getPrayerState().getAdditionalCasSppTeams(),
						game.getGameResult().getPlayerResult(
							thrower));
				}
			} else {
				injuryResultHitPlayer = UtilServerInjury.handleInjury(
					this, new InjuryTypeTTMHitPlayer(), null,
					playerLandedUpon, endCoordinate, null, null, ApothecaryMode.HIT_PLAYER);
			}
			List<DeferredCommand> commands = new ArrayList<>();
			GameOptionBoolean alwaysTurnOver = (GameOptionBoolean) game.getOptions()
				.getOptionWithDefault(GameOptionId.END_TURN_WHEN_HITTING_ANY_PLAYER_WITH_TTM);
			if (alwaysTurnOver.isEnabled() || ((game.isHomePlaying() && game.getTeamHome().hasPlayer(playerLandedUpon))
				|| (!game.isHomePlaying() && game.getTeamAway().hasPlayer(playerLandedUpon)))) {
				commands.add(new HitPlayerTurnOverCommand());
			}

			DropPlayerContext dropPlayerContext = new DropPlayerContext(injuryResultHitPlayer, false, true,
				null, playerLandedUpon.getId(), ApothecaryMode.HIT_PLAYER, false);

			getResult().addReport(new ReportPlayerEvent(playerLandedUpon.getId(), "was hit"));
			publishParameter(new StepParameter(StepParameterKey.STEADY_FOOTING_CONTEXT,
				new SteadyFootingContext(dropPlayerContext, commands)));

			// continue loop in end step
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_COORDINATE, endCoordinate));
			publishParameter(new StepParameter(StepParameterKey.PLAYER_ENTERING_SQUARE, thrownPlayerId));
		} else {
			// put thrown player in target coordinate (ball will be handled in right stuff
			// step), end loop
			game.getFieldModel().setPlayerCoordinate(thrownPlayer, endCoordinate);
			game.getFieldModel().setPlayerState(thrownPlayer, thrownPlayerState);
			game.setDefenderId(null);
			publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_COORDINATE, null));
			publishParameter(new StepParameter(StepParameterKey.PLAYER_ENTERING_SQUARE, thrownPlayerId));
		}

		publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_ID, thrownPlayerId));
		publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_STATE, thrownPlayerState));
		publishParameter(new StepParameter(StepParameterKey.THROWN_PLAYER_HAS_BALL, thrownPlayerHasBall));
		publishParameter(new StepParameter(StepParameterKey.IS_KICKED_PLAYER, isKickedPlayer));
		publishParameter(new StepParameter(StepParameterKey.USING_SWOOP, usingSwoop));
		publishParameter(new StepParameter(StepParameterKey.OLD_DEFENDER_STATE, oldPlayerState));
		publishParameter(new StepParameter(StepParameterKey.IS_CARRIED_PLAYER, isCarriedPlayer));
		game.getFieldModel().setPlayerCoordinate(thrownPlayer, endCoordinate);
		getResult().setNextAction(StepAction.NEXT_STEP);
	}

	// JSON serialization

	@Override
	public JsonObject toJsonValue() {
		JsonObject jsonObject = super.toJsonValue();
		IServerJsonOption.THROWN_PLAYER_ID.addTo(jsonObject, thrownPlayerId);
		IServerJsonOption.THROWN_PLAYER_STATE.addTo(jsonObject, thrownPlayerState);
		IServerJsonOption.THROWN_PLAYER_HAS_BALL.addTo(jsonObject, thrownPlayerHasBall);
		IServerJsonOption.THROWN_PLAYER_COORDINATE.addTo(jsonObject, thrownPlayerCoordinate);
		IServerJsonOption.THROW_SCATTER.addTo(jsonObject, throwScatter);
		IServerJsonOption.IS_KICKED_PLAYER.addTo(jsonObject, isKickedPlayer);
		IServerJsonOption.SCATTER_DIRECTION.addTo(jsonObject, swoopDirection);
		IServerJsonOption.PASS_RESULT.addTo(jsonObject, passResult);
		IServerJsonOption.USING_BULLSEYE.addTo(jsonObject, usingBullseye);
		IServerJsonOption.SCATTER_COUNT.addTo(jsonObject, scatterCount);
		IServerJsonOption.COORDINATE_FROM.addTo(jsonObject, scatterStartCoordinate);
		IServerJsonOption.COORDINATE_TO.addTo(jsonObject, scatterEndCoordinate);
		IServerJsonOption.RE_ROLLING.addTo(jsonObject, reRollingScatter);
		IServerJsonOption.SCATTER_RE_ROLL_DECLINED.addTo(jsonObject, scatterReRollDeclined);
		IServerJsonOption.USING_SWOOP.addTo(jsonObject, usingSwoop);
		IServerJsonOption.OLD_DEFENDER_STATE.addTo(jsonObject, oldPlayerState);
		if (scatterResult != null) {
			IServerJsonOption.SCATTER_RESULT.addTo(jsonObject, scatterResult.toJsonValue());
		}
		IServerJsonOption.IS_CARRIED_PLAYER.addTo(jsonObject, isCarriedPlayer);
		return jsonObject;
	}

	@Override
	public StepInitScatterPlayer initFrom(IFactorySource source, JsonValue jsonValue) {
		super.initFrom(source, jsonValue);
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		thrownPlayerId = IServerJsonOption.THROWN_PLAYER_ID.getFrom(source, jsonObject);
		thrownPlayerState = IServerJsonOption.THROWN_PLAYER_STATE.getFrom(source, jsonObject);
		thrownPlayerHasBall = IServerJsonOption.THROWN_PLAYER_HAS_BALL.getFrom(source, jsonObject);
		thrownPlayerCoordinate = IServerJsonOption.THROWN_PLAYER_COORDINATE.getFrom(source, jsonObject);
		throwScatter = IServerJsonOption.THROW_SCATTER.getFrom(source, jsonObject);
		isKickedPlayer = IServerJsonOption.IS_KICKED_PLAYER.getFrom(source, jsonObject);
		swoopDirection = (Direction) IServerJsonOption.SCATTER_DIRECTION.getFrom(source, jsonObject);
		passResult = (PassResult) IServerJsonOption.PASS_RESULT.getFrom(source, jsonObject);
		usingBullseye = IServerJsonOption.USING_BULLSEYE.getFrom(source, jsonObject);
		scatterCount = IServerJsonOption.SCATTER_COUNT.getFrom(source, jsonObject);
		scatterStartCoordinate = IServerJsonOption.COORDINATE_FROM.getFrom(source, jsonObject);
		scatterEndCoordinate = IServerJsonOption.COORDINATE_TO.getFrom(source, jsonObject);
		reRollingScatter = toPrimitive(IServerJsonOption.RE_ROLLING.getFrom(source, jsonObject));
		scatterReRollDeclined = toPrimitive(IServerJsonOption.SCATTER_RE_ROLL_DECLINED.getFrom(source, jsonObject));
		usingSwoop = IServerJsonOption.USING_SWOOP.getFrom(source, jsonObject);
		oldPlayerState = IServerJsonOption.OLD_DEFENDER_STATE.getFrom(source, jsonObject);
		if (IServerJsonOption.SCATTER_RESULT.isDefinedIn(jsonObject)) {
			scatterResult = new UtilThrowTeamMateSequence.ScatterResult(null, false).initFrom(source,
				IServerJsonOption.SCATTER_RESULT.getFrom(source, jsonObject));
		}
		isCarriedPlayer = IServerJsonOption.IS_CARRIED_PLAYER.getFrom(source, jsonObject);
		return this;
	}

}
