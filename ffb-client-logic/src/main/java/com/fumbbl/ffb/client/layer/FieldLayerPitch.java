package com.fumbbl.ffb.client.layer;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.IconCache;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.ui.GraphicsEnhancer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * @author Kalimar
 */
public class FieldLayerPitch extends FieldLayer {

	private static final Font TEAM_NAME_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 20);

	public FieldLayerPitch(FantasyFootballClient pClient, PitchDimensionProvider pitchDimensionProvider,
			PitchViewport pitchViewport, FontCache fontCache) {
		super(pClient, pitchDimensionProvider, pitchViewport, fontCache);
	}

	public void drawWeather(Weather pWeather) {
		if (pWeather != null) {
			IconCache iconCache = getClient().getUserInterface().getIconCache();
			BufferedImage fieldImage = iconCache.getUnscaledPitch(getClient().getGame(), pWeather);
			if (fieldImage != null) {
				drawPitch(fieldImage);
			}
			drawTeamNames();
		}
	}

	protected void drawPitch(BufferedImage pImage) {
		Graphics2D g2d = createWorldGraphics();
		g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) 1.0));
		g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		// Pitch artwork includes a one-base-unit border around the 780 x 450 grid.
		AffineTransform imageToWorld = AffineTransform.getTranslateInstance(-1, -1);
		imageToWorld.scale((PitchViewport.WORLD_WIDTH + 2.0) / pImage.getWidth(),
				(PitchViewport.WORLD_HEIGHT + 2.0) / pImage.getHeight());
		g2d.drawImage(pImage, imageToWorld, null);
		g2d.dispose();
		Rectangle updatedArea = new Rectangle(0, 0, fImage.getWidth(), fImage.getHeight());
		addUpdatedArea(updatedArea);
	}

	private void drawTeamNames() {

		Game game = getClient().getGame();
		String teamNameHome = game.getTeamHome().getName();
		String teamNameAway = game.getTeamAway().getName();

		if ((teamNameHome != null) && (teamNameAway != null)) {

			teamNameHome = teamNameHome.toUpperCase();
			teamNameAway = teamNameAway.toUpperCase();

			Graphics2D g2d = getGraphicsWithFontAndColor();
			FontMetrics metrics = g2d.getFontMetrics();
			Rectangle2D teamNameBounds = metrics.getStringBounds(teamNameHome, g2d);
			Rectangle2D homeZone = pitchViewport.worldSquare(
					new FieldCoordinate(0, FieldCoordinate.FIELD_HEIGHT / 2));

			g2d.translate(homeZone.getCenterX(), homeZone.getCenterY());
			g2d.rotate(pitchDimensionProvider.isPitchPortrait() ? Math.PI / 2.0 : -Math.PI / 2.0);
			g2d.translate(-teamNameBounds.getCenterX(), -teamNameBounds.getCenterY());
			g2d.drawString(teamNameHome, 0, 0);
			g2d.dispose();

			g2d = getGraphicsWithFontAndColor();
			metrics = g2d.getFontMetrics();
			teamNameBounds = metrics.getStringBounds(teamNameAway, g2d);
			Rectangle2D awayZone = pitchViewport.worldSquare(
					new FieldCoordinate(FieldCoordinate.FIELD_WIDTH - 1, FieldCoordinate.FIELD_HEIGHT / 2));

			g2d.translate(awayZone.getCenterX(), awayZone.getCenterY());
			g2d.rotate(Math.PI / 2.0);
			g2d.translate(-teamNameBounds.getCenterX(), -teamNameBounds.getCenterY());
			g2d.drawString(teamNameAway, 0, 0);
			g2d.dispose();

		}
	}

	private Graphics2D getGraphicsWithFontAndColor() {
		Graphics2D g2d = createWorldGraphics();
		g2d.setColor(Color.WHITE);
		g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
		g2d.setFont(TEAM_NAME_FONT);
		GraphicsEnhancer.applyAAHints(g2d);
		g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		return g2d;
	}

	public void init() {
		clear(true);
		FieldModel fieldModel = getClient().getGame().getFieldModel();
		if (fieldModel != null) {
			Weather weather = fieldModel.getWeather();
			if (weather != null) {
				drawWeather(weather);
				return;
			}
		}
		drawWeather(Weather.INTRO);
	}

}
