package com.fumbbl.ffb.client;

import com.fumbbl.ffb.*;
import com.fumbbl.ffb.client.ui.GraphicsEnhancer;
import com.fumbbl.ffb.client.ui.swing.ScalableIcon;
import com.fumbbl.ffb.marking.PlayerMarker;
import com.fumbbl.ffb.mechanics.GameMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.marking.TransientPlayerMarker;
import com.fumbbl.ffb.model.*;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.UtilUrl;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * @author Kalimar
 */
public class PlayerIconFactory {


	public static BufferedImage decorateIcon(FantasyFootballClient client, BufferedImage icon, String iconProperty,
		DimensionProvider dimensionProvider) {
		IconCache iconCache = client.getUserInterface().getIconCache();

		Dimension maxIconSize = dimensionProvider.dimension(Component.MAX_ICON);
		return decorateIcon(icon, iconCache.getIconByProperty(iconProperty, dimensionProvider), maxIconSize);
	}

	private static BufferedImage decorateIcon(BufferedImage pIcon, BufferedImage pDecoration, Dimension maxIconSize) {
		BufferedImage resultingIcon = new BufferedImage(maxIconSize.width, maxIconSize.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = resultingIcon.createGraphics();

		drawCentered(g2d, pIcon, resultingIcon);
		drawCentered(g2d, pDecoration, resultingIcon);

		g2d.dispose();
		return resultingIcon;
	}

	private static BufferedImage decorateIconTopRight(BufferedImage pIcon, BufferedImage pDecoration, Dimension maxIconSize) {
		BufferedImage resultingIcon = new BufferedImage(maxIconSize.width, maxIconSize.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = resultingIcon.createGraphics();

		drawCentered(g2d, pIcon, resultingIcon);
		drawTopRight(g2d, pDecoration, resultingIcon);

		g2d.dispose();
		return resultingIcon;
	}

	private static void drawCentered(Graphics2D g2d, BufferedImage image, BufferedImage target) {
		if (image != null) {
			int x = (target.getWidth() - image.getWidth()) / 2;
			int y = (target.getHeight() - image.getHeight()) / 2;
			g2d.drawImage(image, x, y, null);
		}
	}

	private static void drawTopRight(Graphics2D g2d, BufferedImage image, BufferedImage target) {
		if (image != null) {
			int x = target.getWidth() - image.getWidth();
			g2d.drawImage(image, x, 0, null);
		}
	}

	private static void markIcon(BufferedImage pIcon, String pText, FontCache fontCache, StyleProvider styleProvider,
		boolean homePlayer, DimensionProvider dimensionProvider, boolean bottom) {
		if ((pIcon != null) && StringTool.isProvided(pText)) {
			Graphics2D g2d = pIcon.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			Color color;
			if (homePlayer) {
				if (bottom) {
					color = styleProvider.getPlayerMarkerHome();
				} else {
					color = styleProvider.getAdditionalPlayerMarkerHome();
				}
			} else {
				if (bottom) {
					color = styleProvider.getPlayerMarkerAway();
				} else {
					color = styleProvider.getAdditionalPlayerMarkerAway();
				}
			}
			g2d.setColor(color);
			g2d.setFont(fontCache.font(Font.BOLD, 12, dimensionProvider));
			FontMetrics metrics = g2d.getFontMetrics();
			Rectangle2D textBounds = metrics.getStringBounds(pText, g2d);
			int x = (int) ((pIcon.getWidth() - textBounds.getWidth()) / 2);
			int y = bottom ? pIcon.getHeight() - metrics.getDescent() : metrics.getHeight();
			g2d.drawString(pText, x, y);
			g2d.dispose();
		}
	}

	public static BufferedImage fadeIcon(BufferedImage pIcon) {
		BufferedImage resultingIcon = null;
		if (pIcon != null) {
			resultingIcon = new BufferedImage(pIcon.getWidth(), pIcon.getHeight(), BufferedImage.TYPE_INT_ARGB);
			Graphics2D g2d = resultingIcon.createGraphics();
			g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
			g2d.drawImage(pIcon, 0, 0, null);
			g2d.dispose();
		}
		return resultingIcon;
	}

	private BufferedImage getPlayerSprite(FantasyFootballClient pClient, Player<?> pPlayer, boolean pHomePlayer,
			boolean pMoving, boolean useHomeColor, boolean swapColors, IconCache iconCache,
			DimensionProvider dimensionProvider) {

		String settingIcons = pClient.getProperty(CommonProperty.SETTING_ICONS);
		BufferedImage icon = null;
		String iconSetUrl = null;

		if (!StringTool.isProvided(settingIcons) || IClientPropertyValue.SETTING_ICONS_TEAM.equals(settingIcons)
				|| (pHomePlayer && IClientPropertyValue.SETTING_ICONS_ROSTER_OPPONENT.equals(settingIcons))) {
			if (pPlayer instanceof ZappedPlayer) {
				iconSetUrl = pClient.getProperty(IIconProperty.ZAPPEDPLAYER_ICONSET_PATH);
			} else {
				iconSetUrl = getIconSetUrl(pPlayer);
			}
		}

		if (!StringTool.isProvided(iconSetUrl) || IClientPropertyValue.SETTING_ICONS_ROSTER_BOTH.equals(settingIcons)
				|| (!pHomePlayer && IClientPropertyValue.SETTING_ICONS_ROSTER_OPPONENT.equals(settingIcons))) {
			if (pPlayer instanceof ZappedPlayer) {
				iconSetUrl = pClient.getProperty(IIconProperty.ZAPPEDPLAYER_ICONSET_PATH);
			} else {
				iconSetUrl = getIconSetUrl(pPlayer.getPosition());
			}
		}

		if (StringTool.isProvided(iconSetUrl) && !IClientPropertyValue.SETTING_ICONS_ABSTRACT.equals(settingIcons)) {
			BufferedImage iconSet = iconCache.getUnscaledIconByUrl(iconSetUrl);
			if (iconSet != null) {
				int iconSize = iconSet.getWidth() / 4;
				int y = pPlayer.getIconSetIndex() * iconSize;
				int x;
				if (useHomeColor) {
					x = (pMoving ? 1 : 0) * iconSize;
				} else {
					x = (pMoving ? 3 : 2) * iconSize;
				}
				int scaledIconSize = dimensionProvider.scale(iconSize);
				icon = new BufferedImage(scaledIconSize, scaledIconSize, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g2d = icon.createGraphics();
				if (swapColors) {
					g2d.drawImage(iconSet, scaledIconSize, 0, 0, scaledIconSize, x, y, x + iconSize, y + iconSize, null);
				} else {
					g2d.drawImage(iconSet, 0, 0, scaledIconSize, scaledIconSize, x, y, x + iconSize, y + iconSize, null);
				}
				g2d.dispose();
			}
		}

		return icon;
	}

	private BufferedImage getAbstractIcon(FantasyFootballClient pClient, Player<?> pPlayer, boolean pMoving,
			boolean useHomeColor, IconCache iconCache, DimensionProvider dimensionProvider) {

		BufferedImage icon = null;
		int fontSize;
		Color fontColor = Color.WHITE;
		Color shadowColor = Color.BLACK;
		BufferedImage playerIcon;
		if ((pPlayer.getPosition() != null) && (PlayerType.BIG_GUY == pPlayer.getPosition().getType())) {
			fontSize = 17;
			if (useHomeColor) {
				playerIcon = iconCache.getIconByProperty(IIconProperty.PLAYER_LARGE_HOME, dimensionProvider);
			} else {
				playerIcon = iconCache.getIconByProperty(IIconProperty.PLAYER_LARGE_AWAY, dimensionProvider);
			}
		} else if (pPlayer.hasSkillProperty(NamedProperties.smallIcon)) {
			fontSize = 13;
			if (useHomeColor) {
				playerIcon = iconCache.getIconByProperty(IIconProperty.PLAYER_SMALL_HOME, dimensionProvider);
			} else {
				playerIcon = iconCache.getIconByProperty(IIconProperty.PLAYER_SMALL_AWAY, dimensionProvider);
			}
		} else {
			fontSize = 15;
			if (useHomeColor) {
				playerIcon = iconCache.getIconByProperty(IIconProperty.PLAYER_NORMAL_HOME, dimensionProvider);
			} else {
				playerIcon = iconCache.getIconByProperty(IIconProperty.PLAYER_NORMAL_AWAY, dimensionProvider);
			}
		}
		if (pMoving) {
			fontColor = Color.YELLOW;
			shadowColor = null;
		}
		if (playerIcon != null) {
			icon = new BufferedImage(playerIcon.getWidth() + 2, playerIcon.getHeight() + 2, BufferedImage.TYPE_INT_ARGB);
			String shorthand = (pPlayer.getPosition() != null) ? pPlayer.getPosition().getShorthand() : "?";
			if (StringTool.isProvided(shorthand)) {
				FontCache fontCache = pClient.getUserInterface().getFontCache();
				Graphics2D g2d = icon.createGraphics();
				GraphicsEnhancer.applyAAHints(g2d);
				g2d.drawImage(playerIcon, 2, 2, null);
				g2d.setFont(fontCache.font(Font.BOLD, fontSize, dimensionProvider));
				FontMetrics metrics = g2d.getFontMetrics();
				Rectangle2D stringBounds = metrics.getStringBounds(shorthand, g2d);
				int baselineX = (icon.getWidth() - (int) stringBounds.getWidth()) / 2;
				int baselineY = ((icon.getHeight() - metrics.getHeight()) / 2) + metrics.getAscent();
				if (shadowColor != null) {
					g2d.setColor(shadowColor);
					g2d.drawString(shorthand, baselineX + 2, baselineY + 2);
				}
				g2d.setColor(fontColor);
				g2d.drawString(shorthand, baselineX + 1, baselineY + 1);
				g2d.dispose();
			}
		}

		return icon;
	}

	public BufferedImage getBasicIcon(FantasyFootballClient pClient, Player<?> pPlayer, boolean pHomePlayer,
			boolean pMoving,
			boolean pWithBall, boolean pWithBomb, DimensionProvider dimensionProvider) {

		if ((pClient == null) || (pPlayer == null)) {
			return null;
		}

		IconCache iconCache = pClient.getUserInterface().getIconCache();

		boolean useHomeColor = pHomePlayer;

		String swapSetting = pClient.getProperty(CommonProperty.SETTING_SWAP_TEAM_COLORS);
		boolean swapColors = IClientPropertyValue.SETTING_SWAP_TEAM_COLORS_ON.equals(swapSetting);

		if (swapColors) {
			useHomeColor = !pHomePlayer;
		}

		BufferedImage icon = getPlayerSprite(pClient, pPlayer, pHomePlayer, pMoving, useHomeColor, swapColors,
				iconCache, dimensionProvider);

		if ((icon == null)) {
			icon = getAbstractIcon(pClient, pPlayer, pMoving, useHomeColor, iconCache, dimensionProvider);
		}

		Dimension maxIconSize = dimensionProvider.dimension(Component.MAX_ICON);

		icon = decorateIcon(icon, null, maxIconSize);

		if (pWithBomb) {
			if (pMoving) {
				icon = decorateIcon(icon,
						iconCache.getIconByProperty(IIconProperty.DECORATION_BOMB_SELECTED, dimensionProvider),
						maxIconSize);
			} else {
				icon = decorateIcon(icon, iconCache.getIconByProperty(IIconProperty.DECORATION_BOMB, dimensionProvider),
						maxIconSize);
			}
		}

		if (pWithBall && !pWithBomb) {
			if (pMoving) {
				icon = decorateIcon(icon,
						iconCache.getIconByProperty(IIconProperty.DECORATION_BALL_SELECTED, dimensionProvider),
						maxIconSize);
			} else {
				icon = decorateIcon(icon, iconCache.getIconByProperty(IIconProperty.DECORATION_BALL, dimensionProvider),
						maxIconSize);
			}
		}
		return icon;

	}

	public ScalableIcon getScalableBasicIcon(FantasyFootballClient client, Player<?> player,
			boolean homePlayer, boolean moving, boolean withBall, boolean withBomb,
			DimensionProvider dimensionProvider) {
		return new ScalableIcon(() -> getBasicIcon(
				client, player, homePlayer, moving, withBall, withBomb, dimensionProvider));
	}

	// a player activated without declaring an action yet keeps the base state but is still the acting player
	private boolean isActivatedWithoutDeclaredAction(Game game, Player<?> player) {
		ActingPlayer actingPlayer = game.getActingPlayer();
		if (actingPlayer.getPlayer() != player) {
			return false;
		}
		GameMechanic mechanic = game.getMechanic(Mechanic.Type.GAME);
		return mechanic.isActivationWithoutDeclaredAction(actingPlayer.getPlayerAction());
	}

	public BufferedImage getIcon(FantasyFootballClient pClient, Player<?> pPlayer, DimensionProvider dimensionProvider) {
		return getIcon(pClient, pPlayer, false, dimensionProvider);
	}

	public BufferedImage getIcon(FantasyFootballClient pClient, Player<?> pPlayer, boolean ignorePlayerState,
		DimensionProvider dimensionProvider) {
		PlayerState playerState = pClient.getGame().getFieldModel().getPlayerState(pPlayer);
		return getIcon(pClient, pPlayer, playerState, ignorePlayerState, dimensionProvider);
	}

	public BufferedImage getIcon(FantasyFootballClient client, Player<?> player, PlayerState playerState,
		DimensionProvider dimensionProvider) {
		return getIcon(client, player, playerState, false, dimensionProvider);
	}

	private BufferedImage getIcon(FantasyFootballClient pClient, Player<?> pPlayer, PlayerState playerState,
		boolean ignorePlayerState, DimensionProvider dimensionProvider) {

		BufferedImage icon = null;
		IconCache iconCache = pClient.getUserInterface().getIconCache();
		Game game = pClient.getGame();

		FieldCoordinate playerCoordinate = game.getFieldModel().getPlayerCoordinate(pPlayer);
		boolean playerOnPitch = FieldCoordinateBounds.FIELD.isInBounds(playerCoordinate);
		boolean withBomb = (playerOnPitch
			&& playerCoordinate.equals(game.getFieldModel().getBombCoordinate()) && !game.getFieldModel().isBombMoving());
		boolean withBall = (playerOnPitch && !game.getFieldModel().isBallMoving()
			&& playerCoordinate.equals(game.getFieldModel().getBallCoordinate()));

		boolean homePlayer = game.getTeamHome().hasPlayer(pPlayer);
		boolean shownAsActing = playerState.getBase() == PlayerState.MOVING || isActivatedWithoutDeclaredAction(game, pPlayer);
		if (ignorePlayerState ||
			(playerState.getBase() != PlayerState.PICKED_UP && playerState.getBase() != PlayerState.IN_THE_AIR)) {
			icon = getBasicIcon(pClient, pPlayer, homePlayer, shownAsActing, withBall,
				withBomb, dimensionProvider);
		}

		boolean fadeIcon = false;
		String decorationProperty1 = null;
		String decorationProperty2 = null;
		String decorationProperty3 = null;
		String decorationProperty4 = null;

		if (icon != null) {
			switch (playerState.getBase()) {
				case PlayerState.BEING_DRAGGED:
					fadeIcon = true;
					break;
				case PlayerState.STANDING:
					fadeIcon = !playerState.isActive();
					break;
				case PlayerState.PRONE:
					fadeIcon = !playerState.isActive();
					decorationProperty2 = IIconProperty.DECORATION_PRONE;
					break;
				case PlayerState.EXHAUSTED:
				case PlayerState.STUNNED:
				case PlayerState.SETUP_PREVENTED:
					decorationProperty2 = IIconProperty.DECORATION_STUNNED;
					break;
				case PlayerState.BLOCKED:
				case PlayerState.FALLING:
				case PlayerState.HIT_ON_GROUND:
					boolean useHomeProperty = game.isHomePlaying();
					if (game.getTurnMode() == TurnMode.TRICKSTER) {
						useHomeProperty = !useHomeProperty;
					}
					if (useHomeProperty) {
						decorationProperty2 = IIconProperty.DECORATION_BLOCK_HOME;
					} else {
						decorationProperty2 = IIconProperty.DECORATION_BLOCK_AWAY;
					}
					break;
				default:
					break;
			}
		}

		if (playerState.isRooted()) {
			if (playerState.isHypnotized()) {
				decorationProperty1 = IIconProperty.DECORATION_ROOTED_HYPNOTIZED;
			} else if (playerState.isConfused()) {
				decorationProperty1 = IIconProperty.DECORATION_ROOTED_CONFUSED;
			} else {
				decorationProperty1 = IIconProperty.DECORATION_ROOTED;
			}
		} else {
			if (playerState.isConfused()) {
				decorationProperty1 = IIconProperty.DECORATION_CONFUSED;
			} else if (playerState.isHypnotized()) {
				decorationProperty1 = IIconProperty.DECORATION_HYPNOTIZED;
			} else if (playerState.isEyeGouged() && !playerState.isCarried()) {
				decorationProperty1 = IIconProperty.DECORATION_EYE_GOUGED;
			}
		}

		if (playerState.isSelectedBlitzTarget()) {
			decorationProperty2 = IIconProperty.DECORATION_BLITZ_TARGET_SELECTED;
		}
		if (playerState.isSelectedGazeTarget()) {
			decorationProperty2 = IIconProperty.DECORATION_GAZE_TARGET_SELECTED;
		}
		if (playerState.isSelectedBlockTarget()) {
			decorationProperty2 = IIconProperty.DECORATION_BLOCK_TARGET;
		}
		if (playerState.isSelectedStabTarget()) {
			decorationProperty2 = IIconProperty.DECORATION_STAB_TARGET;
		}
		ActingPlayer actingPlayer = game.getActingPlayer();
		if ((actingPlayer.getPlayer() == pPlayer) && actingPlayer.isSufferingBloodLust()) {
			decorationProperty1 = IIconProperty.DECORATION_BLOOD_LUST;
		}

		if (playerState.isChomped()) {
			decorationProperty3 = IIconProperty.DECORATION_CHOMPED;
		}

		if ((actingPlayer.getPlayer() == pPlayer)
			&& shownAsActing
			&& IClientPropertyValue.SETTING_MARK_ACTING_PLAYER_ACTION_ON.equals(
				pClient.getProperty(CommonProperty.SETTING_MARK_ACTING_PLAYER_ACTION))) {
			PlayerAction playerAction = actingPlayer.getPlayerAction();
			if (playerAction != null) {
				decorationProperty4 = playerAction.getIconProperty();
			}
		}
		

		Dimension maxIconSize = dimensionProvider.dimension(Component.MAX_ICON);

		if (decorationProperty1 != null) {
			icon = decorateIcon(icon, iconCache.getIconByProperty(decorationProperty1, dimensionProvider), maxIconSize);
		}
		if (decorationProperty2 != null) {
			icon = decorateIcon(icon, iconCache.getIconByProperty(decorationProperty2, dimensionProvider), maxIconSize);
		}
		if (decorationProperty3 != null) {
			icon = decorateIcon(icon, iconCache.getIconByProperty(decorationProperty3, dimensionProvider), maxIconSize);
		}
		if (decorationProperty4 != null) {
			icon = decorateIconTopRight(icon, iconCache.getIconByProperty(decorationProperty4, dimensionProvider), maxIconSize);
		}

		if (fadeIcon) {
			icon = fadeIcon(icon);
			if (!playerState.isActive() && playerState.getBase() != PlayerState.BEING_DRAGGED && playerOnPitch) {
				if (IClientPropertyValue.SETTING_MARK_BLITZING_PLAYER_ON.equals(
					pClient.getProperty(CommonProperty.SETTING_MARK_BLITZING_PLAYER)) 
					&& pPlayer.getId().equals(game.getTurnData().getBlitzingPlayerId())) {
					icon = decorateIcon(icon, iconCache.getIconByProperty(IIconProperty.DECORATION_CHECK_ICON_BLITZ, dimensionProvider),
						maxIconSize);
				} else if (IClientPropertyValue.SETTING_MARK_USED_PLAYERS_CHECK_ICON_GREEN.equals(
					pClient.getProperty(CommonProperty.SETTING_MARK_USED_PLAYERS))) {
					icon = decorateIcon(icon, iconCache.getIconByProperty(IIconProperty.DECORATION_CHECK_ICON_GREEN, dimensionProvider),
						maxIconSize);
				}
			}
		}

		if (icon != null) {
			BufferedImage markings = getPlayerMarkings(pClient, pPlayer, dimensionProvider);
			if (markings != null) {
				Graphics2D g2d = icon.createGraphics();
				g2d.drawImage(markings, 0, 0, null);
				g2d.dispose();
			}
		}

		return icon;

	}

	public BufferedImage getPlayerMarkings(FantasyFootballClient client, Player<?> pPlayer,
			DimensionProvider dimensionProvider) {
		PlayerMarker playerMarker = client.getGame().getFieldModel().getPlayerMarker(pPlayer.getId());
		TransientPlayerMarker transientPlayerMarker = client.getGame().getFieldModel()
				.getTransientPlayerMarker(pPlayer.getId());
		BufferedImage icon = null;
		if (playerMarker != null || transientPlayerMarker != null) {
			Dimension maxIconSize = dimensionProvider.dimension(Component.MAX_ICON);
			icon = new BufferedImage(maxIconSize.width, maxIconSize.height, BufferedImage.TYPE_INT_ARGB);
			boolean homePlayer = client.getGame().getTeamHome().hasPlayer(pPlayer);
			if (transientPlayerMarker == null) {
				markIcon(icon, playerMarker.getHomeText(), client.getUserInterface().getFontCache(),
						client.getUserInterface().getStyleProvider(), homePlayer, dimensionProvider, true);
			} else if (playerMarker == null) {
				markIcon(icon, transientPlayerMarker.getHomeText(), client.getUserInterface().getFontCache(),
						client.getUserInterface().getStyleProvider(), homePlayer, dimensionProvider, true);
			} else {
				switch (transientPlayerMarker.getMode()) {
					case REPLACE:
						markIcon(icon, transientPlayerMarker.getHomeText(), client.getUserInterface().getFontCache(),
								client.getUserInterface().getStyleProvider(), homePlayer, dimensionProvider, true);
						break;
					case APPEND:
						markIcon(icon, playerMarker.getHomeText() + transientPlayerMarker.getHomeText(),
								client.getUserInterface().getFontCache(), client.getUserInterface().getStyleProvider(), homePlayer,
								dimensionProvider, true);
						break;
					case PREPEND:
						markIcon(icon, transientPlayerMarker.getHomeText() + playerMarker.getHomeText(),
								client.getUserInterface().getFontCache(), client.getUserInterface().getStyleProvider(), homePlayer,
								dimensionProvider, true);
						break;
					case ADD:
						markIcon(icon, playerMarker.getHomeText(), client.getUserInterface().getFontCache(),
								client.getUserInterface().getStyleProvider(), homePlayer, dimensionProvider, true);
						markIcon(icon, transientPlayerMarker.getHomeText(), client.getUserInterface().getFontCache(),
								client.getUserInterface().getStyleProvider(), homePlayer, dimensionProvider, false);
						break;
					default:
						break;
				}
			}
		}
		return icon;
	}

	public ScalableIcon getScalableIcon(FantasyFootballClient client, Player<?> player,
			boolean ignorePlayerState, DimensionProvider dimensionProvider) {
		return new ScalableIcon(() -> getIcon(client, player, ignorePlayerState, dimensionProvider));
	}

	public static String getPortraitUrl(Player<?> pPlayer) {
		if (pPlayer != null) {
			if (StringTool.isProvided(pPlayer.getUrlPortrait())) {
				return getIconUrl(pPlayer, pPlayer.getUrlPortrait());
			} else {
				return getPortraitUrl(pPlayer.getPosition());
			}
		}
		return null;
	}

	public static String getPortraitUrl(Position pPosition) {
		if (pPosition != null) {
			return getIconUrl(pPosition, pPosition.getUrlPortrait());
		}
		return null;
	}

	public static String getIconSetUrl(Player<?> pPlayer) {
		if (pPlayer != null) {
			if (StringTool.isProvided(pPlayer.getUrlIconSet())) {
				return getIconUrl(pPlayer, pPlayer.getUrlIconSet());
			} else {
				return getIconSetUrl(pPlayer.getPosition());
			}
		}
		return null;
	}

	public static String getIconSetUrl(Position pPosition) {
		if (pPosition != null) {
			return getIconUrl(pPosition, pPosition.getUrlIconSet());
		}
		return null;
	}

	private static String getIconUrl(Player<?> pPlayer, String pRelativeUrl) {
		if ((pPlayer != null) && StringTool.isProvided(pRelativeUrl)) {
			Team team = pPlayer.getTeam();
			if (team != null) {
				return UtilUrl.createUrl(team.getBaseIconPath(), pRelativeUrl);
			}
		}
		return pRelativeUrl;
	}

	private static String getIconUrl(Position pPosition, String pRelativeUrl) {
		if ((pPosition != null) && StringTool.isProvided(pRelativeUrl)) {
			Roster roster = pPosition.getRoster();
			if (roster != null) {
				return UtilUrl.createUrl(roster.getBaseIconPath(), pRelativeUrl);
			}
		}
		return pRelativeUrl;
	}

}
