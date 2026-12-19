package com.fumbbl.ffb.client.layer;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.client.*;
import com.fumbbl.ffb.client.ui.GraphicsEnhancer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.util.StringTool;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * @author Kalimar
 */
public class FieldLayerTeamLogo extends FieldLayer {

  private static final Color AWAY_COLOR = new Color(0, 0, 255);
  private static final Color HOME_COLOR = new Color(255, 120, 120);
  private static final Font MARKER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 12);

  private static final String[] LETTERS = new String[] { "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L",
      "M", "N" };

  public FieldLayerTeamLogo(FantasyFootballClient pClient, PitchDimensionProvider pitchDimensionProvider,
      PitchViewport pitchViewport, FontCache fontCache) {
    super(pClient, pitchDimensionProvider, pitchViewport, fontCache);
  }

  public void drawDistanceMarkers() {
    for (int x = 1; x < 25; x++) {
      drawDistanceMarker(x);
    }
  }

  public void drawRowMarkers() {
    for (int y = 1; y < 14; y++) {
      drawRowMarker(y);
    }
  }

  private void drawRowMarker(int pY) {
    String distanceString = LETTERS[pY];
    Graphics2D g2d = createWorldGraphics();
    GraphicsEnhancer.applyAAHints(g2d);
    g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    g2d.setFont(MARKER_FONT);
    AffineTransform transform = g2d.getTransform();
    float pixel = (float) (1.0 / pitchViewport.effectiveScale());
    FontMetrics metrics = g2d.getFontMetrics();
    Rectangle2D distanceBounds = metrics.getStringBounds(distanceString, g2d);
    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
    Color heightColor = HOME_COLOR;
    FieldCoordinate homeZone = new FieldCoordinate(1, pY);
    clear(homeZone, true); // marks square as updated
    Rectangle2D dimension = pitchViewport.worldSquare(homeZone);
    float x = (float) dimension.getCenterX();
    float y = (float) dimension.getCenterY();

    if (pitchDimensionProvider.isPitchPortrait()) {
      g2d.rotate(Math.PI / 2, x, y);
      x -= distanceBounds.getWidth() / 2 + pixel;
      y += distanceBounds.getHeight() / 2 + 4;
    } else {
      x -= distanceBounds.getWidth() / 2 + 4;
      y += distanceBounds.getHeight() / 2 - pixel;
    }

    g2d.setColor(Color.BLACK);
    g2d.drawString(distanceString, x + pixel, y + pixel);
    g2d.setColor(heightColor);
    g2d.drawString(distanceString, x, y);

    heightColor = AWAY_COLOR;

    FieldCoordinate lowerLine = new FieldCoordinate(24, pY);
    clear(lowerLine, true); // marks square as updated
    g2d.setTransform(transform);
    dimension = pitchViewport.worldSquare(lowerLine);
    x = (float) dimension.getCenterX();
    y = (float) dimension.getCenterY();

    if (pitchDimensionProvider.isPitchPortrait()) {
      g2d.rotate(Math.PI / 2, x, y);
      x -= distanceBounds.getWidth() / 2 + pixel;
      y += distanceBounds.getHeight() / 2 - 8;
    } else {
      x -= distanceBounds.getWidth() / 2 - 4;
      y += distanceBounds.getHeight() / 2 - pixel;
    }

    g2d.setColor(Color.LIGHT_GRAY);
    g2d.drawString(distanceString, x + pixel, y + pixel);
    g2d.setColor(heightColor);
    g2d.drawString(distanceString, x, y);
    g2d.dispose();
  }

  private void drawDistanceMarker(int pX) {
    int distance = (pX >= 13) ? (25 - pX) : pX;
    String distanceString = Integer.toString(distance);
    Graphics2D g2d = createWorldGraphics();
    GraphicsEnhancer.applyAAHints(g2d);
    g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    g2d.setFont(MARKER_FONT);
    AffineTransform transform = g2d.getTransform();
    float pixel = (float) (1.0 / pitchViewport.effectiveScale());
    FontMetrics metrics = g2d.getFontMetrics();
    Rectangle2D distanceBounds = metrics.getStringBounds(distanceString, g2d);
    Color distanceColor;
    Color shadowColor;
    if (pX >= 13) {
      distanceColor = AWAY_COLOR;
      shadowColor = Color.LIGHT_GRAY;
    } else {
      distanceColor = HOME_COLOR;
      shadowColor = Color.BLACK;
    }
    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
    FieldCoordinate upperLine = new FieldCoordinate(pX, 0);
    clear(upperLine, true); // marks square as updated
    Rectangle2D dimension = pitchViewport.worldSquare(upperLine);
    float x = (float) dimension.getCenterX();
    float y = (float) dimension.getCenterY();

    if (pitchDimensionProvider.isPitchPortrait()) {
      g2d.rotate(Math.PI / 2, x, y);
      x -= distanceBounds.getWidth() / 2 + 4;
      y += distanceBounds.getHeight() / 2 - pixel;
    } else {
      x -= distanceBounds.getWidth() / 2 + pixel;
      y += distanceBounds.getHeight() / 2 - 8;
    }

    g2d.setColor(shadowColor);
    g2d.drawString(distanceString, x + pixel, y + pixel);
    g2d.setColor(distanceColor);
    g2d.drawString(distanceString, x, y);
    FieldCoordinate lowerLine = new FieldCoordinate(pX, 14);
    clear(lowerLine, true); // marks square as updated
    g2d.setTransform(transform);
    dimension = pitchViewport.worldSquare(lowerLine);
    x = (float) dimension.getCenterX();
    y = (float) dimension.getCenterY();

    if (pitchDimensionProvider.isPitchPortrait()) {
      g2d.rotate(Math.PI / 2, x, y);
      x -= distanceBounds.getWidth() / 2 - 4;
      y += distanceBounds.getHeight() / 2 - pixel;
    } else {
      x -= distanceBounds.getWidth() / 2 + pixel;
      y += distanceBounds.getHeight() / 2 + 4;
    }

    g2d.setColor(shadowColor);
    g2d.drawString(distanceString, x + pixel, y + pixel);
    g2d.setColor(distanceColor);
    g2d.drawString(distanceString, x, y);
    g2d.dispose();
  }

  private void drawTeamLogo(Team pTeam, boolean pHomeTeam) {
    if ((pTeam != null) && StringTool.isProvided(pTeam.getLogoUrl())) {
      IconCache iconCache = getClient().getUserInterface().getIconCache();
      BufferedImage teamLogo = iconCache.getUnscaledIconByUrl(IconCache.findTeamLogoUrl(pTeam));
      if (teamLogo != null) {
        Graphics2D g2d = createWorldGraphics();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        double endZoneWidth = LayoutSettings.BASE_SQUARE_SIZE;
        double midfield = PitchViewport.WORLD_WIDTH / 2.0;
        Rectangle2D teamArea = new Rectangle2D.Double(
            pHomeTeam ? endZoneWidth : midfield, 0,
            midfield - endZoneWidth, PitchViewport.WORLD_HEIGHT);

        g2d.clip(teamArea);

        AffineTransform imageToWorld = AffineTransform.getTranslateInstance(
            teamArea.getCenterX(), teamArea.getCenterY());
        if (pitchDimensionProvider.isPitchPortrait()) {
          imageToWorld.quadrantRotate(1);
        }
        imageToWorld.translate(-teamLogo.getWidth() / 2.0, -teamLogo.getHeight() / 2.0);

        g2d.drawImage(teamLogo, imageToWorld, null);
        g2d.dispose();
      }
    }
  }

  public void init() {
    clear(true);
    Game game = getClient().getGame();
    String markingsSetting = getClient().getProperty(CommonProperty.SETTING_PITCH_MARKINGS);
    if (IClientPropertyValue.SETTING_PITCH_MARKINGS_ON.equals(markingsSetting)) {
      drawDistanceMarkers();
    }
    String rowMarkingsSetting = getClient().getProperty(CommonProperty.SETTING_PITCH_MARKINGS_ROW);
    if (IClientPropertyValue.SETTING_PITCH_MARKINGS_ROW_ON.equals(rowMarkingsSetting)) {
      drawRowMarkers();
    }
    String teamLogosSetting = getClient().getProperty(CommonProperty.SETTING_TEAM_LOGOS);
    if (IClientPropertyValue.SETTING_TEAM_LOGOS_BOTH.equals(teamLogosSetting)) {
      drawTeamLogo(game.getTeamHome(), true);
      drawTeamLogo(game.getTeamAway(), false);
    }
    if (IClientPropertyValue.SETTING_TEAM_LOGOS_OWN.equals(teamLogosSetting)) {
      drawTeamLogo(game.getTeamHome(), true);
    }
  }

}
