package com.fumbbl.ffb.client;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.PlayerType;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.marking.PlayerMarker;
import com.fumbbl.ffb.marking.TransientPlayerMarker;
import com.fumbbl.ffb.mechanics.GameMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.ZappedPlayer;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.util.StringTool;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public final class PlayerAppearance {

	String iconSetUrl;
	int spriteRow;
	boolean homeColor;
	boolean acting;
	boolean mirrored;

	String abstractIconProperty;
	String shorthand;
	Color shorthandColor;
	int shorthandFontSize;

	boolean drawBody;
	String possessionDecoration;

	final List<String> decorations = new ArrayList<>();
	String actionDecoration;
	boolean faded;
	String checkDecoration;

	String topMarking;
	Color topMarkingColor;
	String bottomMarking;
	Color bottomMarkingColor;

	private PlayerAppearance() {
	}

	public static PlayerAppearance basic(FantasyFootballClient client, Player<?> player,
			boolean homePlayer, boolean acting, boolean withBall, boolean withBomb) {

		PlayerAppearance appearance = new PlayerAppearance();
		appearance.drawBody = true;
		appearance.acting = acting;

		appearance.selectSprite(client, player, homePlayer);
		appearance.selectAbstractIcon(player);
		appearance.selectPossession(withBall, withBomb);

		return appearance;
	}

	public static PlayerAppearance fromPlayer(FantasyFootballClient client, Player<?> player) {
		return fromPlayer(client, player, false);
	}

	public static PlayerAppearance fromPlayer(FantasyFootballClient client, Player<?> player,
			boolean ignorePlayerState) {
		PlayerState playerState = client.getGame().getFieldModel().getPlayerState(player);
		return fromPlayer(client, player, playerState, ignorePlayerState);
	}

	public static PlayerAppearance fromPlayer(FantasyFootballClient client, Player<?> player,
			PlayerState playerState) {
		return fromPlayer(client, player, playerState, false);
	}

	public boolean isVisible() {
		return drawBody || !decorations.isEmpty() || actionDecoration != null;
	}

	static PlayerAppearance fromPlayer(FantasyFootballClient client, Player<?> player,
			PlayerState playerState, boolean ignorePlayerState) {

		Game game = client.getGame();
		FieldModel fieldModel = game.getFieldModel();
		FieldCoordinate coordinate = fieldModel.getPlayerCoordinate(player);

		boolean homePlayer = game.getTeamHome().hasPlayer(player);
		boolean playerOnPitch = FieldCoordinateBounds.FIELD.isInBounds(coordinate);
		boolean acting = playerState.getBase() == PlayerState.MOVING || isActivatedWithoutDeclaredAction(game, player);
		boolean withBomb = playerOnPitch && coordinate.equals(fieldModel.getBombCoordinate()) && !fieldModel.isBombMoving();
		boolean withBall = playerOnPitch && !fieldModel.isBallMoving() && coordinate.equals(fieldModel.getBallCoordinate());

		PlayerAppearance appearance = basic(client, player, homePlayer, acting, withBall, withBomb);

		appearance.drawBody = ignorePlayerState ||
				(playerState.getBase() != PlayerState.PICKED_UP && playerState.getBase() != PlayerState.IN_THE_AIR);

		appearance.selectDecorations(game, player, playerState);
		appearance.selectOpacity(playerState);
		appearance.selectActionDecoration(client, player);
		appearance.selectCheckDecoration(client, player, playerState, playerOnPitch);
		appearance.selectMarkings(client, player, homePlayer);

		return appearance;
	}

	// a player activated without declaring an action yet keeps the base state but
	// is still the acting player
	private static boolean isActivatedWithoutDeclaredAction(Game game, Player<?> player) {
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (actingPlayer.getPlayer() != player) {
			return false;
		}
		GameMechanic mechanic = game.getMechanic(Mechanic.Type.GAME);
		return mechanic.isActivationWithoutDeclaredAction(actingPlayer.getPlayerAction());
	}

	private void selectSprite(FantasyFootballClient client, Player<?> player, boolean homePlayer) {
		String swapSetting = client.getProperty(CommonProperty.SETTING_SWAP_TEAM_COLORS);
		mirrored = IClientPropertyValue.SETTING_SWAP_TEAM_COLORS_ON.equals(swapSetting);
		homeColor = mirrored ? !homePlayer : homePlayer;

		String settingIcons = client.getProperty(CommonProperty.SETTING_ICONS);
		if (IClientPropertyValue.SETTING_ICONS_ABSTRACT.equals(settingIcons)) {
			return;
		}

		if (player instanceof ZappedPlayer) {
			iconSetUrl = client.getProperty(IIconProperty.ZAPPEDPLAYER_ICONSET_PATH);
		} else {
			if (!StringTool.isProvided(settingIcons) || IClientPropertyValue.SETTING_ICONS_TEAM.equals(settingIcons)
					|| (homePlayer && IClientPropertyValue.SETTING_ICONS_ROSTER_OPPONENT.equals(settingIcons))) {
				iconSetUrl = PlayerIconFactory.getIconSetUrl(player);
			}

			if (!StringTool.isProvided(iconSetUrl)) {
				iconSetUrl = PlayerIconFactory.getIconSetUrl(player.getPosition());
			}
		}

		spriteRow = player.getIconSetIndex();
	}

	private void selectAbstractIcon(Player<?> player) {
		if ((player.getPosition() != null) && (PlayerType.BIG_GUY == player.getPosition().getType())) {
			shorthandFontSize = 17;
			abstractIconProperty = homeColor ? IIconProperty.PLAYER_LARGE_HOME : IIconProperty.PLAYER_LARGE_AWAY;
		} else if (player.hasSkillProperty(NamedProperties.smallIcon)) {
			shorthandFontSize = 13;
			abstractIconProperty = homeColor ? IIconProperty.PLAYER_SMALL_HOME : IIconProperty.PLAYER_SMALL_AWAY;
		} else {
			shorthandFontSize = 15;
			abstractIconProperty = homeColor ? IIconProperty.PLAYER_NORMAL_HOME : IIconProperty.PLAYER_NORMAL_AWAY;
		}

		shorthand = (player.getPosition() != null) ? player.getPosition().getShorthand() : "?";
		shorthandColor = acting ? Color.YELLOW : Color.WHITE;
	}

	private void selectPossession(boolean withBall, boolean withBomb) {
		if (withBomb) {
			possessionDecoration = acting ? IIconProperty.DECORATION_BOMB_SELECTED : IIconProperty.DECORATION_BOMB;
		} else if (withBall) {
			possessionDecoration = acting ? IIconProperty.DECORATION_BALL_SELECTED : IIconProperty.DECORATION_BALL;
		}
	}

	private void selectDecorations(Game game, Player<?> player, PlayerState playerState) {
		selectStatusDecoration(game, player, playerState);
		selectStateDecoration(game, playerState);

		if (playerState.isChomped()) {
			decorations.add(IIconProperty.DECORATION_CHOMPED);
		}
	}

	private void selectStatusDecoration(Game game, Player<?> player, PlayerState playerState) {
		ActingPlayer actingPlayer = game.getActingPlayer();

		if ((actingPlayer.getPlayer() == player) && actingPlayer.isSufferingBloodLust()) {
			decorations.add(IIconProperty.DECORATION_BLOOD_LUST);
		} else if (playerState.isRooted()) {
			if (playerState.isHypnotized()) {
				decorations.add(IIconProperty.DECORATION_ROOTED_HYPNOTIZED);
			} else if (playerState.isConfused()) {
				decorations.add(IIconProperty.DECORATION_ROOTED_CONFUSED);
			} else {
				decorations.add(IIconProperty.DECORATION_ROOTED);
			}
		} else if (playerState.isConfused()) {
			decorations.add(IIconProperty.DECORATION_CONFUSED);
		} else if (playerState.isHypnotized()) {
			decorations.add(IIconProperty.DECORATION_HYPNOTIZED);
		} else if (playerState.isEyeGouged() && !playerState.isCarried()) {
			decorations.add(IIconProperty.DECORATION_EYE_GOUGED);
		}
	}

	private void selectStateDecoration(Game game, PlayerState playerState) {
		if (playerState.isSelectedStabTarget()) {
			decorations.add(IIconProperty.DECORATION_STAB_TARGET);
		} else if (playerState.isSelectedBlockTarget()) {
			decorations.add(IIconProperty.DECORATION_BLOCK_TARGET);
		} else if (playerState.isSelectedGazeTarget()) {
			decorations.add(IIconProperty.DECORATION_GAZE_TARGET_SELECTED);
		} else if (playerState.isSelectedBlitzTarget()) {
			decorations.add(IIconProperty.DECORATION_BLITZ_TARGET_SELECTED);
		} else if (drawBody) {
			switch (playerState.getBase()) {
				case PlayerState.PRONE:
					decorations.add(IIconProperty.DECORATION_PRONE);
					break;
				case PlayerState.EXHAUSTED:
				case PlayerState.STUNNED:
				case PlayerState.SETUP_PREVENTED:
					decorations.add(IIconProperty.DECORATION_STUNNED);
					break;
				case PlayerState.BLOCKED:
				case PlayerState.FALLING:
				case PlayerState.HIT_ON_GROUND:
					boolean useHomeProperty = game.isHomePlaying();
					if (game.getTurnMode() == TurnMode.TRICKSTER) {
						useHomeProperty = !useHomeProperty;
					}
					if (useHomeProperty) {
						decorations.add(IIconProperty.DECORATION_BLOCK_HOME);
					} else {
						decorations.add(IIconProperty.DECORATION_BLOCK_AWAY);
					}
					break;
				default:
					break;
			}
		}
	}

	private void selectOpacity(PlayerState playerState) {
		if (drawBody) {
			switch (playerState.getBase()) {
				case PlayerState.BEING_DRAGGED:
					faded = true;
					break;
				case PlayerState.STANDING:
				case PlayerState.PRONE:
					faded = !playerState.isActive();
					break;
				default:
					break;
			}
		}
	}

	private void selectActionDecoration(FantasyFootballClient client, Player<?> player) {
		ActingPlayer actingPlayer = client.getGame().getActingPlayer();

		if ((actingPlayer.getPlayer() == player)
				&& acting
				&& IClientPropertyValue.SETTING_MARK_ACTING_PLAYER_ACTION_ON.equals(
						client.getProperty(CommonProperty.SETTING_MARK_ACTING_PLAYER_ACTION))) {
			PlayerAction playerAction = actingPlayer.getPlayerAction();
			if (playerAction != null) {
				actionDecoration = playerAction.getIconProperty();
			}
		}
	}

	private void selectCheckDecoration(FantasyFootballClient client, Player<?> player,
			PlayerState playerState, boolean playerOnPitch) {

		if (faded && !playerState.isActive() && playerState.getBase() != PlayerState.BEING_DRAGGED && playerOnPitch) {
			if (IClientPropertyValue.SETTING_MARK_BLITZING_PLAYER_ON.equals(
					client.getProperty(CommonProperty.SETTING_MARK_BLITZING_PLAYER))
					&& player.getId().equals(client.getGame().getTurnData().getBlitzingPlayerId())) {
				checkDecoration = IIconProperty.DECORATION_CHECK_ICON_BLITZ;
			} else if (IClientPropertyValue.SETTING_MARK_USED_PLAYERS_CHECK_ICON_GREEN.equals(
					client.getProperty(CommonProperty.SETTING_MARK_USED_PLAYERS))) {
				checkDecoration = IIconProperty.DECORATION_CHECK_ICON_GREEN;
			}
		}
	}

	private void selectMarkings(FantasyFootballClient client, Player<?> player, boolean homePlayer) {
		FieldModel fieldModel = client.getGame().getFieldModel();
		PlayerMarker playerMarker = fieldModel.getPlayerMarker(player.getId());
		TransientPlayerMarker transientPlayerMarker = fieldModel.getTransientPlayerMarker(player.getId());

		if (playerMarker == null && transientPlayerMarker == null) {
			return;
		}

		StyleProvider styleProvider = client.getUserInterface().getStyleProvider();
		bottomMarkingColor = homePlayer ? styleProvider.getPlayerMarkerHome() : styleProvider.getPlayerMarkerAway();

		if (transientPlayerMarker == null) {
			bottomMarking = playerMarker.getHomeText();
		} else if (playerMarker == null) {
			bottomMarking = transientPlayerMarker.getHomeText();
		} else {
			switch (transientPlayerMarker.getMode()) {
				case REPLACE:
					bottomMarking = transientPlayerMarker.getHomeText();
					break;
				case APPEND:
					bottomMarking = playerMarker.getHomeText() + transientPlayerMarker.getHomeText();
					break;
				case PREPEND:
					bottomMarking = transientPlayerMarker.getHomeText() + playerMarker.getHomeText();
					break;
				case ADD:
					bottomMarking = playerMarker.getHomeText();
					topMarking = transientPlayerMarker.getHomeText();
					topMarkingColor = homePlayer
							? styleProvider.getAdditionalPlayerMarkerHome()
							: styleProvider.getAdditionalPlayerMarkerAway();
					break;
				default:
					break;
			}
		}
	}

}