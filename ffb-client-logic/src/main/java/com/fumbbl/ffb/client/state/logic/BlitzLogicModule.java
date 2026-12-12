package com.fumbbl.ffb.client.state.logic;

import com.fumbbl.ffb.ClientStateId;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.net.ClientCommunication;
import com.fumbbl.ffb.client.state.logic.interaction.InteractionResult;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.TargetSelectionState;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.util.UtilCards;
import com.fumbbl.ffb.util.UtilPlayer;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class BlitzLogicModule extends MoveLogicModule {
	protected final BlockLogicExtension extension;

	public BlitzLogicModule(FantasyFootballClient client) {
		super(client);
		extension = new BlockLogicExtension(client);
	}

	@Override
	public ClientStateId getId() {
		return ClientStateId.BLITZ;
	}

	@Override
	public boolean playerActivationUsed() {
		FieldModel fieldModel = client.getGame().getFieldModel();
		if (fieldModel.getTargetSelectionState() == null) {
			return super.playerActivationUsed();
		}
		return fieldModel.getTargetSelectionState().isCommitted();
	}

	@Override
	public InteractionResult playerInteraction(Player<?> player) {
		Game game = client.getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (player == actingPlayer.getPlayer()) {
			return super.playerInteraction(player);
		} else {
			if (isGoForItPending(game, actingPlayer)) {
				return InteractionResult.selectAction(actionContext(actingPlayer));
			} else {
				if (!actingPlayer.hasBlocked()) {
					return extension.playerInteraction(player, true, isMultiBlock(actingPlayer));
				}
			}
		}
		return InteractionResult.ignore();
	}

	/**
	 * The opponent a block action applies to when it is not chosen for a specific player, e.g. by hotkey: the blitz
	 * target, provided clicking on it would start the block and offer the action. Without a nominated target (BB2016)
	 * this is the only opponent the acting player can block. Never the acting player, as the server would let the
	 * player block themselves.
	 */
	public Optional<Player<?>> blitzTargetFor(ClientAction action) {
		Game game = client.getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (actingPlayer.hasBlocked() || isGoForItPending(game, actingPlayer)) {
			return Optional.empty();
		}
		return blitzTarget(game).filter(target -> target != actingPlayer.getPlayer() && extension.canBlock(target, true)
			&& extension.blockActionContext(actingPlayer, target, isMultiBlock(actingPlayer)).getActions().contains(action));
	}

	private Optional<Player<?>> blitzTarget(Game game) {
		TargetSelectionState targetSelectionState = game.getFieldModel().getTargetSelectionState();
		if (targetSelectionState != null) {
			return Optional.ofNullable(game.getPlayerById(targetSelectionState.getSelectedPlayerId()));
		}
		FieldCoordinate coordinate = game.getFieldModel().getPlayerCoordinate(game.getActingPlayer().getPlayer());
		Player<?>[] adjacentOpponents = UtilPlayer.findAdjacentBlockablePlayers(game, game.getTeamAway(), coordinate);
		List<Player<?>> blockableOpponents = Arrays.stream(adjacentOpponents)
			.filter(opponent -> extension.canBlock(opponent, true))
			.collect(Collectors.toList());
		if (blockableOpponents.size() != 1) {
			return Optional.empty();
		}
		return Optional.of(blockableOpponents.get(0));
	}

	private boolean isGoForItPending(Game game, ActingPlayer actingPlayer) {
		return UtilPlayer.isNextMoveGoingForIt(game) && !actingPlayer.isGoingForIt();
	}

	private boolean isMultiBlock(ActingPlayer actingPlayer) {
		return actingPlayer.getPlayerAction() == PlayerAction.MULTIPLE_BLOCK;
	}

	@Override
	public InteractionResult playerPeek(Player<?> player) {
		Game game = client.getGame();
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (!actingPlayer.hasBlocked() && extension.isBlockable(game, player)) {
			return InteractionResult.perform();
		} else {
			return InteractionResult.reset();
		}
	}

	protected PlayerAction moveAction() {
		return PlayerAction.BLITZ_MOVE;
	}

	protected void sendCommand(ActingPlayer actingPlayer, FieldCoordinate coordinateFrom, FieldCoordinate[] pCoordinates) {
		client.getCommunication().sendPlayerBlitzMove(actingPlayer.getPlayerId(), coordinateFrom, pCoordinates);
	}

	@Override
	public Set<ClientAction> availableActions() {
		return new HashSet<ClientAction>() {{
			add(ClientAction.END_MOVE);
			add(ClientAction.JUMP);
			add(ClientAction.MOVE);
			add(ClientAction.FUMBLEROOSKIE);
			add(ClientAction.BOUNDING_LEAP);
			add(ClientAction.GORED_BY_THE_BULL);
			add(ClientAction.INCORPOREAL);
			add(ClientAction.ILL_CARRY_YOU);
			addAll(extension.availableActions());
		}};
	}

	@Override
	protected void performAvailableAction(Player<?> player, ClientAction action) {
		if (player != null) {
			ClientCommunication communication = client.getCommunication();
			Game game = client.getGame();
			ActingPlayer actingPlayer = game.getActingPlayer();
			switch (action) {
				case END_MOVE:
					communication.sendActingPlayer(null, null, false);
					break;
				case JUMP:
					if (isJumpAvailableAsNextMove(game, actingPlayer, false)) {
						communication.sendActingPlayer(player, actingPlayer.getPlayerAction(), !actingPlayer.isJumping());
					}
					break;
				case MOVE:
					if (actingPlayer.isSufferingBloodLust()) {
						client.getCommunication().sendActingPlayer(player, moveAction(), actingPlayer.isJumping());
					}
					break;
				case FUMBLEROOSKIE:
					communication.sendUseFumblerooskie();
					break;
				case BOUNDING_LEAP:
					isBoundingLeapAvailable(game, actingPlayer).ifPresent(skill ->
						communication.sendUseSkill(skill, true, actingPlayer.getPlayerId()));
					break;
				case GORED_BY_THE_BULL:
					//TODO almost identical to block kind logic but is not sending the block command probably because we handle frenzy blocks here?
					if (isGoredAvailable()) {
						UtilCards.getUnusedSkillWithProperty(actingPlayer.getPlayer(), NamedProperties.canAddBlockDie).ifPresent(goredSkill ->
							communication.sendUseSkill(goredSkill, true, actingPlayer.getPlayerId()));
					}
					break;
				case INCORPOREAL:
					if (isIncorporealAvailable(actingPlayer)) {
						Skill skill = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canAvoidDodging);
						boolean active = actingPlayer.getPlayer().hasActiveEnhancement(skill);
						client.getCommunication().sendUseSkill(skill, !active, actingPlayer.getPlayer().getId());
					}
					break;
				case ILL_CARRY_YOU:
					if (isIllCarryYouAvailable(actingPlayer)) {
						Skill skill = actingPlayer.getPlayer().getSkillWithProperty(NamedProperties.canCarryPartner);
						client.getCommunication().sendUseSkill(skill, true, actingPlayer.getPlayer().getId());
					}
					break;
				default:
					extension.performAvailableAction(player, action);
					break;
			}
		}
	}

	public boolean isGoredAvailable() {
		return extension.isGoredAvailable();
	}
}
