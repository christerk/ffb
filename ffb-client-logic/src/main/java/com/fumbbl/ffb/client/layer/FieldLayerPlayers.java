package com.fumbbl.ffb.client.layer;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.client.*;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.marking.PlayerMarker;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * @author Kalimar
 */
public class FieldLayerPlayers extends FieldLayer {

	public FieldLayerPlayers(FantasyFootballClient pClient, PitchDimensionProvider pitchDimensionProvider,
			PitchViewport pitchViewport, FontCache fontCache) {
		super(pClient, pitchDimensionProvider, pitchViewport, fontCache);
	}

	public void refresh(FieldCoordinateBounds pBounds) {
		if (pBounds != null) {
			for (FieldCoordinate fieldCoordinate : pBounds.fieldCoordinates()) {
				updateBallAndPlayers(fieldCoordinate, false);
			}
		}
	}

	public void updateBallAndPlayers(FieldCoordinate pCoordinate, boolean pPlayerOverBall) {
		if ((pCoordinate != null) && !pCoordinate.isBoxCoordinate()) {
			Game game = getClient().getGame();
			Dimension maxIconSize = pitchDimensionProvider.unscaledDimension(Component.MAX_ICON);
			AffineTransform transform = pitchViewport.uprightToLocalTransform(pCoordinate, maxIconSize.width,
					maxIconSize.height, 1.0);
			Rectangle area = transform.createTransformedShape(new Rectangle(maxIconSize)).getBounds();
			clear(area, true); // also adds updated area
			Graphics2D g2d = getImage().createGraphics();
			g2d.setClip(area);
			FieldCoordinate[] adjacentCoordinates = game.getFieldModel().findAdjacentCoordinates(pCoordinate,
					FieldCoordinateBounds.FIELD, 1, true);
			for (FieldCoordinate adjacentCoordinate : adjacentCoordinates) {
				if (pPlayerOverBall) {
					drawBall(g2d, adjacentCoordinate);
					drawPlayer(g2d, adjacentCoordinate);
					drawBomb(g2d, adjacentCoordinate); // moving bomb always on top
				} else {
					drawPlayer(g2d, adjacentCoordinate);
					drawBall(g2d, adjacentCoordinate);
					drawBomb(g2d, adjacentCoordinate); // moving bomb always on top
				}
			}
		}
	}

	private void drawPlayer(Graphics2D pG2d, FieldCoordinate pCoordinate) {
		if (pCoordinate != null) {
			List<Player<?>> players = getClient().getGame().getFieldModel().getPlayers(pCoordinate);
			if (players != null) {
				for (Player<?> player : players) {
					PlayerIconFactory playerIconFactory = getClient().getUserInterface().getPlayerIconFactory();
					BufferedImage icon = playerIconFactory.getIcon(getClient(), player, pitchDimensionProvider);
					if (icon != null) {
						Graphics2D graphics = createSpriteGraphics(pG2d, pCoordinate, icon, 1.0);
						graphics.drawImage(icon, 0, 0, null);
						playerIconFactory.drawPlayerMarkings(getClient(), player, graphics, icon.getWidth(), icon.getHeight());
						graphics.dispose();
					}
				}
			}
		}
	}

	private void drawBall(Graphics2D pG2d, FieldCoordinate pCoordinate) {
		Game game = getClient().getGame();
		PlayerAction playerAction = game.getThrowerAction();
		FieldModel fieldModel = game.getFieldModel();
		UserInterface userInterface = getClient().getUserInterface();
		if (pCoordinate.equals(fieldModel.getBallCoordinate()) && fieldModel.isBallMoving()) {
			IconCache iconCache = userInterface.getIconCache();
			BufferedImage ballIcon = iconCache.getIconByProperty(IIconProperty.GAME_BALL, pitchDimensionProvider);
			if (!fieldModel.isBallInPlay()) {
				ballIcon = PlayerIconFactory.fadeIcon(ballIcon);
			}

			if (fieldModel.isOutOfBounds() && (playerAction == null || !playerAction.isBomb())) {
				ballIcon = PlayerIconFactory.decorateIcon(getClient(), ballIcon, IIconProperty.DECORATION_OUT_OF_BOUNDS,
						pitchDimensionProvider);
			}
			Rectangle2D bounds = centeredBounds(pCoordinate, ballIcon.getWidth(), ballIcon.getHeight());
			pG2d.drawImage(ballIcon, AffineTransform.getTranslateInstance(bounds.getX(), bounds.getY()), null);
		}
	}

	private void drawBomb(Graphics2D pG2d, FieldCoordinate pCoordinate) {
		Game game = getClient().getGame();
		PlayerAction playerAction = game.getThrowerAction();
		FieldModel fieldModel = game.getFieldModel();
		UserInterface userInterface = getClient().getUserInterface();
		if (pCoordinate.equals(fieldModel.getBombCoordinate()) && fieldModel.isBombMoving()) {
			IconCache iconCache = userInterface.getIconCache();
			BufferedImage bombIcon = iconCache.getIconByProperty(IIconProperty.GAME_BOMB, pitchDimensionProvider);
			if (fieldModel.isOutOfBounds() && playerAction != null && playerAction.isBomb()) {
				bombIcon = PlayerIconFactory.decorateIcon(getClient(), bombIcon, IIconProperty.DECORATION_OUT_OF_BOUNDS,
						pitchDimensionProvider);
			}
			Rectangle2D bounds = centeredBounds(pCoordinate, bombIcon.getWidth(), bombIcon.getHeight());
			pG2d.drawImage(bombIcon, AffineTransform.getTranslateInstance(bounds.getX(), bounds.getY()), null);
		}
	}

	public void updatePlayerMarker(PlayerMarker pPlayerMarker) {
		if (pPlayerMarker == null) {
			return;
		}
		Game game = getClient().getGame();
		Player<?> player = game.getPlayerById(pPlayerMarker.getPlayerId());
		if (player == null) {
			return;
		}
		FieldCoordinate playerCoordinate = game.getFieldModel().getPlayerCoordinate(player);
		updateBallAndPlayers(playerCoordinate, true);
	}

	public void init() {
		clear(true);
		FieldModel fieldModel = getClient().getGame().getFieldModel();
		if (fieldModel != null) {
			FieldCoordinate[] playerCoordinates = fieldModel.getPlayerCoordinates();
			for (FieldCoordinate playerCoordinate : playerCoordinates) {
				updateBallAndPlayers(playerCoordinate, true);
			}
			updateBallAndPlayers(fieldModel.getBallCoordinate(), false);
			if (fieldModel.getBombCoordinate() != null) {
				updateBallAndPlayers(fieldModel.getBombCoordinate(), false);
			}
		}
	}

}
