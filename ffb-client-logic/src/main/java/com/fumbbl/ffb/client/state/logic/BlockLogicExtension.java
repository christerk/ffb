package com.fumbbl.ffb.client.state.logic;

import com.fumbbl.ffb.*;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.factory.LogicPluginFactory;
import com.fumbbl.ffb.client.net.ClientCommunication;
import com.fumbbl.ffb.client.state.logic.interaction.ActionContext;
import com.fumbbl.ffb.client.state.logic.interaction.InteractionResult;
import com.fumbbl.ffb.client.state.logic.plugin.BlockLogicExtensionPlugin;
import com.fumbbl.ffb.client.state.logic.plugin.LogicPlugin;
import com.fumbbl.ffb.model.*;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.util.UtilCards;
import com.fumbbl.ffb.util.UtilPlayer;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class BlockLogicExtension extends LogicModule {

	private final BlockLogicExtensionPlugin plugin;

	public BlockLogicExtension(FantasyFootballClient client) {
		super(client);
		LogicPluginFactory factory = client.getGame().getFactory(FactoryType.Factory.LOGIC_PLUGIN);
		plugin = (BlockLogicExtensionPlugin) factory.forType(LogicPlugin.Type.BLOCK);
	}

	@Override
	public ClientStateId getId() {
		throw new UnsupportedOperationException("getId not implemented for extensions");
	}

	public Set<ClientAction> availableActions() {
		return new HashSet<ClientAction>() {{
			add(ClientAction.BLOCK);
			add(ClientAction.STAB);
			add(ClientAction.CHAINSAW);
			add(ClientAction.PROJECTILE_VOMIT);
			add(ClientAction.TREACHEROUS);
			add(ClientAction.WISDOM);
			add(ClientAction.RAIDING_PARTY);
			add(ClientAction.LOOK_INTO_MY_EYES);
			add(ClientAction.BALEFUL_HEX);
			add(ClientAction.BLACK_INK);
			add(ClientAction.BREATHE_FIRE);
			add(ClientAction.AUTO_GAZE_ZOAT);
			addAll(plugin.availableActions());
		}};
	}

	@Override
	public ActionContext actionContext(ActingPlayer actingPlayer) {

		ActionContext actionContext = new ActionContext();

		if (isTreacherousAvailable(actingPlayer)) {
			actionContext.add(ClientAction.TREACHEROUS);
		}
		if (isWisdomAvailable(actingPlayer)) {
			actionContext.add(ClientAction.WISDOM);
		}
		if (isRaidingPartyAvailable(actingPlayer)) {
			actionContext.add(ClientAction.RAIDING_PARTY);
		}
		if (isLookIntoMyEyesAvailable(actingPlayer)) {
			actionContext.add(ClientAction.LOOK_INTO_MY_EYES);
		}
		if (isBalefulHexAvailable(actingPlayer)) {
			actionContext.add(ClientAction.BALEFUL_HEX);
		}
		if (isBlackInkAvailable(actingPlayer)) {
			actionContext.add(ClientAction.BLACK_INK);
		}
		if (isCatchOfTheDayAvailable(actingPlayer)) {
			actionContext.add(ClientAction.CATCH_OF_THE_DAY);
		}
		if (isZoatGazeAvailable(actingPlayer)) {
			actionContext.add(ClientAction.AUTO_GAZE_ZOAT);
		}
		return plugin.actionContext(actingPlayer, actionContext, this);
	}

	/**
	 * @param defender the opponent the block is aimed at, null if there is no specific one: actions that depend on the
	 *                 defender, like Chomp, are only offered for a specific one
	 */
	public ActionContext blockActionContext(ActingPlayer actingPlayer, Player<?> defender, boolean multiBlock) {
		Player<?> attacker = actingPlayer.getPlayer();
		ActionContext actionContext = new ActionContext();
		if (attacker.hasSkillProperty(NamedProperties.providesStabBlockAlternative)) {
			actionContext.add(ClientAction.STAB);
		}
		if (attacker.hasSkillProperty(NamedProperties.providesChainsawBlockAlternative) && !multiBlock) {
			actionContext.add(ClientAction.CHAINSAW);
		}
		Optional<Skill> vomitSkill = UtilCards.getUnusedSkillWithProperty(attacker, NamedProperties.canPerformArmourRollInsteadOfBlockThatMightFail);
		if (vomitSkill.isPresent() && !multiBlock) {
			if (vomitSkill.get().hasSkillProperty(NamedProperties.canUseVomitAfterBlock)) {
				actionContext.add(Influences.VOMIT_DUE_TO_PUTRID_REGURGITATION);
			}
			actionContext.add(ClientAction.PROJECTILE_VOMIT);
		}

		Optional<Skill> fireSkill = UtilCards.getUnusedSkillWithProperty(attacker, NamedProperties.canPerformArmourRollInsteadOfBlockThatMightFailWithTurnover);
		if (fireSkill.isPresent() && !multiBlock) {
			actionContext.add(ClientAction.BREATHE_FIRE);
		}

		if (isGoredAvailable()) {
			actionContext.add(ClientAction.GORED_BY_THE_BULL);
		}
		actionContext.add(ClientAction.BLOCK);

		return plugin.blockActionContext(actingPlayer, defender, multiBlock, actionContext, this);
	}

	public void performAvailableAction(Player<?> player, ClientAction action) {
		ClientCommunication communication = client.getCommunication();
		ActingPlayer actingPlayer = client.getGame().getActingPlayer();
		switch (action) {
			case BLOCK:
				block(actingPlayer.getPlayerId(), player, false, false, false, false, false);
				break;
			case STAB:
				block(actingPlayer.getPlayerId(), player, true, false, false, false, false);
				break;
			case CHAINSAW:
				block(actingPlayer.getPlayerId(), player, false, true, false, false, false);
				break;
			case PROJECTILE_VOMIT:
				block(actingPlayer.getPlayerId(), player, false, false, true, false, false);
				break;
			case TREACHEROUS:
				Skill skill = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canStabTeamMateForBall);
				communication.sendUseSkill(skill, true, actingPlayer.getPlayerId());
				break;
			case WISDOM:
				communication.sendUseWisdom();
				break;
			case RAIDING_PARTY:
				Skill raidingSkill = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canMoveOpenTeamMate);
				communication.sendUseSkill(raidingSkill, true, actingPlayer.getPlayerId());
				break;
			case LOOK_INTO_MY_EYES:
				UtilCards.getUnusedSkillWithProperty(actingPlayer.getPlayer(), NamedProperties.canStealBallFromOpponent)
					.ifPresent(lookSkill -> communication.sendUseSkill(lookSkill, true, actingPlayer.getPlayerId()));
				break;
			case BALEFUL_HEX:
				Skill balefulSkill = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canMakeOpponentMissTurn);
				communication.sendUseSkill(balefulSkill, true, actingPlayer.getPlayerId());
				break;
			case BLACK_INK:
				Skill blackInk = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canGazeAutomatically);
				communication.sendUseSkill(blackInk, true, actingPlayer.getPlayerId());
				break;
			case BREATHE_FIRE:
				block(actingPlayer.getPlayerId(), player, false, false, false, true, false);
				break;
			case AUTO_GAZE_ZOAT:
				Skill zoatGazeInkSkill = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canGazeAutomaticallyThreeSquaresAway);
				communication.sendUseSkill(zoatGazeInkSkill, true, actingPlayer.getPlayerId());
				break;
			default:
				plugin.performAvailableAction(action, actingPlayer, this, communication, player);
				break;

		}
	}

	public void block(String pActingPlayerId, Player<?> pDefender, boolean pUsingStab,
										boolean usingChainsaw, boolean usingVomit, boolean usingBreatheFire, boolean usingChomp) {
		client.getCommunication().sendBlock(pActingPlayerId, pDefender, pUsingStab, usingChainsaw, usingVomit, usingBreatheFire, usingChomp);
	}

	@Override
	public InteractionResult playerInteraction(Player<?> player) {
		return playerInteraction(player, false, false);
	}

	public InteractionResult playerInteraction(Player<?> pDefender, boolean pDoBlitz, boolean multiBlock) {
		if (pDefender == null) {
			return InteractionResult.ignore();
		}

		Game game = client.getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();

		if (canBlock(pDefender, pDoBlitz)) {
			FieldCoordinate defenderCoordinate = game.getFieldModel().getPlayerCoordinate(pDefender);
			if (UtilCards.hasUnusedSkillWithProperty(actingPlayer.getPlayer(), NamedProperties.providesBlockAlternative) || (isGoredAvailable() && pDoBlitz)) {
				return InteractionResult.selectAction(blockActionContext(actingPlayer, pDefender, multiBlock));
			} else if (game.getFieldModel().getDiceDecoration(defenderCoordinate) != null) {
				block(actingPlayer.getPlayerId(), pDefender, false, false, false, false, false);
				return InteractionResult.handled();
			}
		}
		return InteractionResult.ignore();
	}

	/**
	 * Whether the acting player can block the given defender right now, i.e. clicking on the defender starts the block.
	 *
	 * @param doBlitz whether the block is part of a blitz, which requires the acting player to have movement left
	 */
	public boolean canBlock(Player<?> defender, boolean doBlitz) {
		Game game = client.getGame();
		PlayerState playerState = game.getFieldModel().getPlayerState(game.getActingPlayer().getPlayer());
		// rooted players can not move but still spend movement for the blitz action
		return isBlockable(game, defender)
			&& (!doBlitz || plugin.playerCanNotMove(playerState) || UtilPlayer.isNextMovePossible(game, false));
	}

	public boolean isBlockable(Game game, Player<?> pPlayer) {
		ActingPlayer actingPlayer = game.getActingPlayer();
		FieldCoordinate defenderCoordinate = game.getFieldModel().getPlayerCoordinate(pPlayer);
		FieldCoordinate attackerCoordinate = game.getFieldModel().getPlayerCoordinate(actingPlayer.getPlayer());
		return isValidBlitzTarget(game, pPlayer) && (defenderCoordinate.isAdjacent(attackerCoordinate) || actingPlayer.getPlayerAction() == PlayerAction.VICIOUS_VINES)
			&& (game.getFieldModel().getDiceDecoration(defenderCoordinate) != null);
	}

	public boolean isValidBlitzTarget(Game game, Player<?> pPlayer) {
		if (pPlayer != null) {
			FieldModel fieldModel = game.getFieldModel();
			PlayerState defenderState = fieldModel.getPlayerState(pPlayer);
			FieldCoordinate defenderCoordinate = fieldModel.getPlayerCoordinate(pPlayer);
			return (defenderState.canBeBlocked() && game.getTeamAway().hasPlayer(pPlayer) && (defenderCoordinate != null)
				&& (fieldModel.getTargetSelectionState() == null || pPlayer.getId().equals(fieldModel.getTargetSelectionState().getSelectedPlayerId())));
		}
		return false;
	}

	public boolean isGoredAvailable() {
		Game game = client.getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		TargetSelectionState targetSelectionState = game.getFieldModel().getTargetSelectionState();
		if (targetSelectionState != null && UtilCards.hasUnusedSkillWithProperty(actingPlayer, NamedProperties.canAddBlockDie)) {
			FieldCoordinate targetCoordinate = game.getFieldModel().getPlayerCoordinate(game.getPlayerById(targetSelectionState.getSelectedPlayerId()));
			FieldCoordinate playerCoordinate = game.getFieldModel().getPlayerCoordinate(actingPlayer.getPlayer());
			DiceDecoration diceDecoration = game.getFieldModel().getDiceDecoration(targetCoordinate);
			Player<?> defender = game.getPlayerById(targetSelectionState.getSelectedPlayerId());
			boolean opponentCanMove = UtilCards.hasUnusedSkillWithProperty(defender, NamedProperties.canMoveBeforeBeingBlocked);
			return diceDecoration != null
				&& (diceDecoration.getNrOfDice() == 1 || diceDecoration.getNrOfDice() == 2 || (diceDecoration.getNrOfDice() == 3 && opponentCanMove))
				&& targetCoordinate.isAdjacent(playerCoordinate);
		}

		return false;
	}
}
