package com.fumbbl.ffb.client;

import com.fumbbl.ffb.*;
import com.fumbbl.ffb.client.ui.GraphicsEnhancer;
import com.fumbbl.ffb.client.ui.swing.ScalableIcon;
import com.fumbbl.ffb.model.*;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.UtilUrl;

import java.awt.*;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * @author Kalimar
 */
public class PlayerIconFactory {

	private static final Font MARKER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 12);

	public static BufferedImage decorateIcon(FantasyFootballClient client, BufferedImage icon, String iconProperty,
			DimensionProvider dimensionProvider) {
		IconCache iconCache = client.getUserInterface().getIconCache();

		Dimension maxIconSize = dimensionProvider.dimension(Component.MAX_ICON);
		return decorateIcon(icon, iconCache.getIconByProperty(iconProperty, dimensionProvider), maxIconSize);
	}

	private static BufferedImage decorateIcon(BufferedImage pIcon, BufferedImage pDecoration, Dimension maxIconSize) {
		BufferedImage resultingIcon = new BufferedImage(maxIconSize.width, maxIconSize.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = resultingIcon.createGraphics();

		drawCentered(g2d, pIcon, maxIconSize);
		drawCentered(g2d, pDecoration, maxIconSize);

		g2d.dispose();
		return resultingIcon;
	}

	private static void drawCentered(Graphics2D g2d, BufferedImage image, Dimension target) {
		if (image != null) {
			int x = (target.width - image.getWidth()) / 2;
			int y = (target.height - image.getHeight()) / 2;
			g2d.drawImage(image, x, y, null);
		}
	}

	private static void drawTopRight(Graphics2D g2d, BufferedImage image, Dimension target) {
		if (image != null) {
			int x = target.width - image.getWidth();
			g2d.drawImage(image, x, 0, null);
		}
	}

	private static void markIcon(Graphics2D graphics, String text, Color color,
			int width, int height, boolean bottom) {

		if (StringTool.isProvided(text)) {
			graphics.setColor(color);
			LineMetrics metrics = MARKER_FONT.getLineMetrics(text, graphics.getFontRenderContext());
			Rectangle2D textBounds = MARKER_FONT.getStringBounds(text, graphics.getFontRenderContext());
			float x = (float) ((width - textBounds.getWidth()) / 2);
			float y = bottom ? height - metrics.getDescent() : metrics.getHeight();
			graphics.drawString(text, x, y);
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

	private void drawPlayerSprite(Graphics2D graphics, BufferedImage iconSet, PlayerAppearance appearance,
			Dimension maxIconSize) {

		int iconSize = iconSet.getWidth() / 4;
		int column = (appearance.homeColor ? 0 : 2) + (appearance.acting ? 1 : 0);

		int sourceX = column * iconSize;
		int sourceY = appearance.spriteRow * iconSize;

		int x = (maxIconSize.width - iconSize) / 2;
		int y = (maxIconSize.height - iconSize) / 2;

		if (appearance.mirrored) {
			graphics.drawImage(iconSet, x + iconSize, y, x, y + iconSize,
					sourceX, sourceY, sourceX + iconSize, sourceY + iconSize, null);
		} else {
			graphics.drawImage(iconSet, x, y, x + iconSize, y + iconSize,
					sourceX, sourceY, sourceX + iconSize, sourceY + iconSize, null);
		}
	}

	private void drawAbstractIcon(Graphics2D graphics, PlayerAppearance appearance,
			IconCache iconCache, Dimension maxIconSize) {

		BufferedImage playerIcon = iconCache.getUnscaledIconByProperty(appearance.abstractIconProperty);

		if (playerIcon != null && StringTool.isProvided(appearance.shorthand)) {
			int width = playerIcon.getWidth() + 2;
			int height = playerIcon.getHeight() + 2;
			int x = (maxIconSize.width - width) / 2;
			int y = (maxIconSize.height - height) / 2;

			Graphics2D g2d = (Graphics2D) graphics.create(x, y, width, height);
			GraphicsEnhancer.applyAAHints(g2d);
			g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			g2d.drawImage(playerIcon, 2, 2, null);
			g2d.setFont(new Font(Font.SANS_SERIF, Font.BOLD, appearance.shorthandFontSize));

			Font font = g2d.getFont();
			LineMetrics metrics = font.getLineMetrics(appearance.shorthand, g2d.getFontRenderContext());
			Rectangle2D stringBounds = font.getStringBounds(appearance.shorthand, g2d.getFontRenderContext());
			float baselineX = (width - (float) stringBounds.getWidth()) / 2;
			float baselineY = (height - metrics.getHeight()) / 2 + metrics.getAscent();

			if (!appearance.acting) {
				g2d.setColor(Color.BLACK);
				g2d.drawString(appearance.shorthand, baselineX + 2, baselineY + 2);
			}

			g2d.setColor(appearance.shorthandColor);
			g2d.drawString(appearance.shorthand, baselineX + 1, baselineY + 1);
			g2d.dispose();
		}
	}

	public BufferedImage getBasicIcon(FantasyFootballClient pClient, Player<?> pPlayer, boolean pHomePlayer,
			boolean pMoving,
			boolean pWithBall, boolean pWithBomb, DimensionProvider dimensionProvider) {

		if ((pClient == null) || (pPlayer == null)) {
			return null;
		}

		Dimension size = dimensionProvider.dimension(Component.MAX_ICON);
		BufferedImage icon = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = icon.createGraphics();
		double scale = dimensionProvider.effectiveScale();
		graphics.scale(scale, scale);
		PlayerAppearance appearance = PlayerAppearance.basic(pClient, pPlayer, pHomePlayer, pMoving, pWithBall, pWithBomb);
		IconCache iconCache = pClient.getUserInterface().getIconCache();
		drawBasicPlayer(graphics, appearance, iconCache, dimensionProvider.unscaledDimension(Component.MAX_ICON));
		graphics.dispose();
		return icon;
	}

	private void drawBasicPlayer(Graphics2D graphics, PlayerAppearance appearance, IconCache iconCache,
			Dimension maxIconSize) {

		graphics.clipRect(0, 0, maxIconSize.width, maxIconSize.height);
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

		BufferedImage iconSet = null;
		if (StringTool.isProvided(appearance.iconSetUrl)) {
			iconSet = iconCache.getUnscaledIconByUrl(appearance.iconSetUrl);
		}

		if (iconSet != null) {
			drawPlayerSprite(graphics, iconSet, appearance, maxIconSize);
		} else {
			drawAbstractIcon(graphics, appearance, iconCache, maxIconSize);
		}

		if (appearance.possessionDecoration != null) {
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			drawCentered(graphics, iconCache.getUnscaledIconByProperty(appearance.possessionDecoration), maxIconSize);
		}
	}

	public ScalableIcon getScalableBasicIcon(FantasyFootballClient client, Player<?> player,
			boolean homePlayer, boolean moving, boolean withBall, boolean withBomb,
			DimensionProvider dimensionProvider) {
		return new ScalableIcon(() -> getBasicIcon(client, player, homePlayer, moving, withBall, withBomb,
				dimensionProvider));
	}

	public ScalableIcon getScalableIcon(FantasyFootballClient client, Player<?> player,
			boolean ignorePlayerState, DimensionProvider dimensionProvider) {
		return new ScalableIcon(() -> {
			BufferedImage icon = getIcon(client, player, ignorePlayerState, dimensionProvider);
			if (icon != null) {
				return icon;
			}
			// A suppressed player still occupies a Swing icon slot.
			Dimension size = dimensionProvider.dimension(Component.MAX_ICON);
			return new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		});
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

	private BufferedImage getIcon(FantasyFootballClient client, Player<?> player, PlayerState playerState,
			boolean ignorePlayerState, DimensionProvider dimensionProvider) {
		Dimension size = dimensionProvider.dimension(Component.MAX_ICON);
		BufferedImage icon = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = icon.createGraphics();
		double scale = dimensionProvider.effectiveScale();
		graphics.scale(scale, scale);
		boolean visible = drawPlayer(client, player, playerState, ignorePlayerState, graphics, dimensionProvider);
		graphics.dispose();
		return visible ? icon : null;
	}

	/**
	 * Draws the current player into a caller-owned sprite context, including
	 * markings.
	 */
	public void drawPlayer(FantasyFootballClient client, Player<?> player, Graphics2D graphics,
			DimensionProvider dimensionProvider) {
		PlayerState playerState = client.getGame().getFieldModel().getPlayerState(player);
		drawPlayer(client, player, playerState, false, graphics, dimensionProvider);
	}

	private boolean drawPlayer(FantasyFootballClient client, Player<?> player, PlayerState playerState,
			boolean ignorePlayerState, Graphics2D graphics, DimensionProvider dimensionProvider) {

		PlayerAppearance appearance = PlayerAppearance.fromPlayer(client, player, playerState, ignorePlayerState);

		if (!appearance.isVisible()) {
			return false;
		}

		IconCache iconCache = client.getUserInterface().getIconCache();
		Dimension maxIconSize = dimensionProvider.unscaledDimension(Component.MAX_ICON);

		graphics.clipRect(0, 0, maxIconSize.width, maxIconSize.height);

		if (appearance.faded) {
			drawFadedPlayer(graphics, appearance, iconCache, maxIconSize);
		} else {
			if (appearance.drawBody) {
				drawBasicPlayer(graphics, appearance, iconCache, maxIconSize);
			}
			drawDecorations(graphics, appearance, iconCache, maxIconSize);
		}

		if (appearance.checkDecoration != null) {
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			drawCentered(graphics, iconCache.getUnscaledIconByProperty(appearance.checkDecoration), maxIconSize);
		}

		drawPlayerMarkings(graphics, appearance, maxIconSize);
		return true;
	}

	private void drawFadedPlayer(Graphics2D graphics, PlayerAppearance appearance,
			IconCache iconCache, Dimension maxIconSize) {

		AffineTransform transform = graphics.getTransform();
		Rectangle bounds = transform.createTransformedShape(new Rectangle(maxIconSize)).getBounds();
		BufferedImage group = new BufferedImage(bounds.width, bounds.height, BufferedImage.TYPE_INT_ARGB);

		Graphics2D artwork = group.createGraphics();
		artwork.translate(-bounds.x, -bounds.y);
		artwork.transform(transform);
		drawBasicPlayer(artwork, appearance, iconCache, maxIconSize);
		drawDecorations(artwork, appearance, iconCache, maxIconSize);
		artwork.dispose();

		Graphics2D faded = (Graphics2D) graphics.create();
		faded.setTransform(new AffineTransform());
		faded.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
		faded.drawImage(group, bounds.x, bounds.y, null);
		faded.dispose();
	}

	private void drawPlayerMarkings(Graphics2D graphics, PlayerAppearance appearance, Dimension maxIconSize) {
		if (appearance.bottomMarking != null || appearance.topMarking != null) {
			GraphicsEnhancer.applyAAHints(graphics);
			graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			graphics.setFont(MARKER_FONT);
			graphics.clipRect(0, 0, maxIconSize.width, maxIconSize.height);

			markIcon(graphics, appearance.bottomMarking, appearance.bottomMarkingColor,
					maxIconSize.width, maxIconSize.height, true);
			markIcon(graphics, appearance.topMarking, appearance.topMarkingColor,
					maxIconSize.width, maxIconSize.height, false);
		}
	}

	private void drawDecorations(Graphics2D graphics, PlayerAppearance appearance,
			IconCache iconCache, Dimension maxIconSize) {

		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

		for (String decoration : appearance.decorations) {
			drawCentered(graphics, iconCache.getUnscaledIconByProperty(decoration), maxIconSize);
		}

		if (appearance.actionDecoration != null) {
			drawTopRight(graphics, iconCache.getUnscaledIconByProperty(appearance.actionDecoration), maxIconSize);
		}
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
