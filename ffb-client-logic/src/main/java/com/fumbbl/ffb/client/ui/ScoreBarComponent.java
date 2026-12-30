package com.fumbbl.ffb.client.ui;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.client.ClientData;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.IconCache;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.layout.LayoutPanel;
import com.fumbbl.ffb.client.util.UtilClientGraphics;
import com.fumbbl.ffb.mechanics.GameMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.util.StringTool;

import javax.swing.ToolTipManager;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author Kalimar
 */
public class ScoreBarComponent extends LayoutPanel implements MouseMotionListener {

	private static final String _TURN = "Turn";

	private final FontCache fontCache;
	private Font scoreFont;
	private Font turnNumberFont;
	private Font turnTextFont;

	private final DimensionProvider dimensionProvider;
	private final StyleProvider styleProvider;
	private Rectangle weatherLocation;
	private Rectangle spectatorLocation;
	private Rectangle coachBannedHome;
	private Rectangle coachBannedAway;
	private Rectangle cheeringFansHome;
	private Rectangle cheeringFansAway;
	private Rectangle plankHome;
	private Rectangle plankAway;

	private final FantasyFootballClient fClient;

	private int fTurnHome;
	private int fTurnAway;
	private int fHalf;
	private int fScoreHome;
	private int fScoreAway;
	private int spectatorCount;
	private int fCheeringFansBlockAssistHome;
	private int fCheeringFansBlockAssistAway;
	private Weather fWeather;
	private boolean fCoachBannedHome;
	private boolean fCoachBannedAway;
	private boolean fRefreshNecessary;
	private BufferedImage fImage;
	private ClientLayout renderedLayout;
	private double renderedGuiScale;
	private Font spectatorFont;
	private final List<String> spectators = new ArrayList<>();

	public ScoreBarComponent(FantasyFootballClient pClient, DimensionProvider dimensionProvider,
													 StyleProvider styleProvider, FontCache fontCache) {
		super(Component.SCORE_BOARD);
		setOpaque(false);
		fClient = pClient;
		this.dimensionProvider = dimensionProvider;
		this.styleProvider = styleProvider;
		setLayout(null);
		ToolTipManager.sharedInstance().registerComponent(this);
		fRefreshNecessary = true;
		addMouseMotionListener(this);
		this.fontCache = fontCache;
	}

	private int lineHeight() {
		return dimensionProvider.scale(32);
	}

	private void drawScore() {
		Graphics2D g2d = fImage.createGraphics();
		GraphicsEnhancer.applyAAHints(g2d);

		if (styleProvider.getFrameBackground() == null) {
			IconCache iconCache = getClient().getUserInterface().getIconCache();
			BufferedImage home = iconCache.getUnscaledIconByProperty(IIconProperty.SCOREBAR_PLANK_HOME);
			BufferedImage away = iconCache.getUnscaledIconByProperty(IIconProperty.SCOREBAR_PLANK_AWAY);

			g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2d.drawImage(home, plankHome.x, plankHome.y, plankHome.width, plankHome.height, null);
			g2d.drawImage(away, plankAway.x, plankAway.y, plankAway.width, plankAway.height, null);
		}
		String scoreHome = Integer.toString(fScoreHome);
		String scoreAway = Integer.toString(fScoreAway);
		g2d.setFont(scoreFont);
		FontMetrics fontMetrics = g2d.getFontMetrics();
		Rectangle2D boundsHome = fontMetrics.getStringBounds(scoreHome, g2d);
		int x;
		int scoreInset = dimensionProvider.scale(22);
		x = plankHome.x + plankHome.width - scoreInset - (int) boundsHome.getWidth() / 2;
		int y = ((lineHeight() + fontMetrics.getHeight()) / 2) - fontMetrics.getDescent() - 1;
		if (dimensionProvider.getLayout() == ClientLayout.SQUARE) {
			y += lineHeight();
		}
		UtilClientGraphics.drawShadowedText(g2d, scoreHome, x, y, styleProvider);
		Rectangle2D boundsAway = fontMetrics.getStringBounds(scoreAway, g2d);
		x = plankAway.x + scoreInset - (int) boundsAway.getWidth() / 2;
		UtilClientGraphics.drawShadowedText(g2d, scoreAway, x, y, styleProvider);
		g2d.dispose();
	}

	private void drawTurn() {
		Graphics2D g2d = fImage.createGraphics();
		GraphicsEnhancer.applyAAHints(g2d);
		Game game = getClient().getGame();

		String turn = game.getTurnDataHome().getTurnNr() + " / " +
			game.getTurnDataAway().getTurnNr();

		g2d.setFont(turnNumberFont);
		FontMetrics metricsInts = g2d.getFontMetrics();
		int yInts = ((lineHeight() + metricsInts.getHeight()) / 2) - metricsInts.getDescent() - 1;
		Rectangle2D turnBounds = metricsInts.getStringBounds(turn, g2d);

		g2d.setFont(turnTextFont);
		FontMetrics metricsText = g2d.getFontMetrics();
		int yText = ((lineHeight() + metricsText.getHeight()) / 2) - metricsText.getDescent();
		Rectangle2D turnPrefixBounds = metricsText.getStringBounds(_TURN, g2d);

		String period;
		if (game.getHalf() > 2) {
			period = "Overtime";
		} else if (game.getHalf() > 1) {
			period = "2nd half";
		} else {
			period = "1st half";
		}

		String half = "of " + period;
		Rectangle2D halfBounds = metricsText.getStringBounds(half, g2d);

		int gap = dimensionProvider.scale(10);
		int length = (int) (turnPrefixBounds.getWidth() + turnBounds.getWidth() + halfBounds.getWidth());

		int x;
		if (dimensionProvider.getLayout() == ClientLayout.SQUARE) {
			x = (getWidth() - length - dimensionProvider.scale(20)) / 2;
		} else {
			x = 4;
			if (x + length + 2 * gap > cheeringFansHome.x - dimensionProvider.scale(4)) {
				turn = turn.replace(" / ", "/");
				half = period;
				gap = dimensionProvider.scale(4);
				turnBounds = metricsInts.getStringBounds(turn, g2d);
			}
		}

		g2d.setFont(turnTextFont);
		UtilClientGraphics.drawShadowedText(g2d, _TURN, x, yText, styleProvider);
		x += (int) turnPrefixBounds.getWidth() + gap;
		g2d.setFont(turnNumberFont);
		UtilClientGraphics.drawShadowedText(g2d, turn, x, yInts, styleProvider);
		x += (int) turnBounds.getWidth() + gap;
		g2d.setFont(turnTextFont);
		UtilClientGraphics.drawShadowedText(g2d, half, x, yText, styleProvider);
		g2d.dispose();
	}

	private void drawSpectators() {
		if (spectatorCount > 0) {
			Graphics2D g2d = fImage.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			IconCache iconCache = getClient().getUserInterface().getIconCache();
			BufferedImage spectatorsImage = iconCache.getIconByProperty(IIconProperty.SCOREBAR_SPECTATORS, dimensionProvider);
			g2d.drawImage(spectatorsImage, spectatorLocation.x, spectatorLocation.y, null);
			g2d.setFont(spectatorFont);
			String spectatorString = Integer.toString(spectatorCount);
			UtilClientGraphics.drawShadowedText(g2d, spectatorString, spectatorLocation.x + dimensionProvider.scale(61),
					spectatorLocation.y + dimensionProvider.scale(21), styleProvider);
			g2d.dispose();
		}
	}

	private void drawBannedCoaches() {
		if (fCoachBannedHome || fCoachBannedAway) {
			Graphics2D g2d = fImage.createGraphics();
			IconCache iconCache = getClient().getUserInterface().getIconCache();
			if (fCoachBannedHome) {
				BufferedImage coachBannedImage = iconCache.getIconByProperty(IIconProperty.SCOREBAR_COACH_BANNED_HOME, dimensionProvider);
				g2d.drawImage(coachBannedImage, coachBannedHome.x, coachBannedHome.y, null);
			}
			if (fCoachBannedAway) {
				BufferedImage coachBannedImage = iconCache.getIconByProperty(IIconProperty.SCOREBAR_COACH_BANNED_AWAY, dimensionProvider);
				g2d.drawImage(coachBannedImage, coachBannedAway.x, coachBannedAway.y, null);
			}
			g2d.dispose();
		}
	}

	private void drawCheeringFansBlockAssist() {
		if (fCheeringFansBlockAssistHome > 0 || fCheeringFansBlockAssistAway > 0) {
			Graphics2D g2d = fImage.createGraphics();
			IconCache iconCache = getClient().getUserInterface().getIconCache();

		if (fCheeringFansBlockAssistHome > 0) {
			String iconProperty = fCheeringFansBlockAssistHome > 2
				? IIconProperty.SCOREBAR_CHEERING_FANS_HOME_3
				: fCheeringFansBlockAssistHome > 1
					? IIconProperty.SCOREBAR_CHEERING_FANS_HOME_2
					: IIconProperty.SCOREBAR_CHEERING_FANS_HOME_1;
			BufferedImage icon = iconCache.getIconByProperty(iconProperty, dimensionProvider);
			g2d.drawImage(icon, cheeringFansHome.x, cheeringFansHome.y, null);
		}

		if (fCheeringFansBlockAssistAway > 0) {
			String iconProperty = fCheeringFansBlockAssistAway > 2
				? IIconProperty.SCOREBAR_CHEERING_FANS_AWAY_3
				: fCheeringFansBlockAssistAway > 1
					? IIconProperty.SCOREBAR_CHEERING_FANS_AWAY_2
					: IIconProperty.SCOREBAR_CHEERING_FANS_AWAY_1;
			BufferedImage icon = iconCache.getIconByProperty(iconProperty, dimensionProvider);
			g2d.drawImage(icon, cheeringFansAway.x, cheeringFansAway.y, null);
		}

			g2d.dispose();
		}
	}

	private void drawWeather() {
		if (fWeather != null) {
			String weatherIconProperty = null;
			switch (fWeather) {
				case BLIZZARD:
					weatherIconProperty = IIconProperty.WEATHER_BLIZZARD;
					break;
				case INTRO:
					weatherIconProperty = IIconProperty.WEATHER_INTRO;
					break;
				case NICE:
					weatherIconProperty = IIconProperty.WEATHER_NICE;
					break;
				case POURING_RAIN:
					weatherIconProperty = IIconProperty.WEATHER_RAIN;
					break;
				case SWELTERING_HEAT:
					weatherIconProperty = IIconProperty.WEATHER_HEAT;
					break;
				case VERY_SUNNY:
					weatherIconProperty = IIconProperty.WEATHER_SUNNY;
					break;
			}
			if (StringTool.isProvided(weatherIconProperty)) {
				IconCache iconCache = getClient().getUserInterface().getIconCache();
				BufferedImage weatherIcon = iconCache.getUnscaledIconByProperty(weatherIconProperty);
				Graphics2D g2d = fImage.createGraphics();
				g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g2d.drawImage(weatherIcon, weatherLocation.x, weatherLocation.y,
						weatherLocation.width, weatherLocation.height, null);
				g2d.dispose();
			}
		}
	}

	public void init() {
		fTurnHome = 0;
		fTurnAway = 0;
		fScoreHome = 0;
		fScoreAway = 0;
		spectatorCount = 0;
		fCheeringFansBlockAssistHome = 0;
		fCheeringFansBlockAssistAway = 0;
		fWeather = null;
		fRefreshNecessary = true;
		spectators.clear();
		refresh();
	}

	public void layoutChanged() {
		if (fImage == null || fImage.getWidth() != getWidth() || fImage.getHeight() != getHeight()
				|| renderedLayout != dimensionProvider.getLayout()
				|| renderedGuiScale != dimensionProvider.effectiveScale()) {
			refreshGraphics();
		}
	}

	public void refreshGraphics() {
		fImage = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);

		int left = 0;
		int center = getWidth() / 2;
		int right = getWidth();

		int plankY = dimensionProvider.getLayout() == ClientLayout.SQUARE ? 32 : 0;
		plankAway = anchoredBounds(center, 18, plankY, 108, 32);
		plankHome = mirroredBounds(plankAway);

		switch (dimensionProvider.getLayout()) {
			case SQUARE:
				coachBannedHome = anchoredBounds(left, 1, 0, 36, 32);
				coachBannedAway = anchoredBounds(right, -37, 0, 36, 32);
				spectatorLocation = anchoredBounds(left, 1, 64, 81, 32);
				cheeringFansHome = anchoredBounds(center, -42, 64, 32, 32);
				cheeringFansAway = anchoredBounds(center, 10, 64, 32, 32);
				weatherLocation = anchoredBounds(right, -40, 64, 40, 32);
				break;

			default:
				coachBannedAway = anchoredBounds(plankAway.x + plankAway.width, 8, 0, 32, 32);
				coachBannedHome = mirroredBounds(coachBannedAway);
				cheeringFansAway = anchoredBounds(coachBannedAway.x + coachBannedAway.width, 10, 0, 32, 32);
				cheeringFansHome = mirroredBounds(cheeringFansAway);
				spectatorLocation = anchoredBounds(right, -132, 0, 81, 32);
				weatherLocation = anchoredBounds(right, -41, 0, 40, 32);
				break;
		}
		fRefreshNecessary = true;
		refresh();
		renderedLayout = dimensionProvider.getLayout();
		renderedGuiScale = dimensionProvider.effectiveScale();
	}

	private Rectangle anchoredBounds(int anchorX, int x, int y, int width, int height) {
		Rectangle bounds = dimensionProvider.scale(new Rectangle(x, y, width, height));
		bounds.x += anchorX;
		return bounds;
	}

	private Rectangle mirroredBounds(Rectangle bounds) {
		return new Rectangle(getWidth() - bounds.x - bounds.width,
				bounds.y, bounds.width, bounds.height);
	}

	public void refresh() {
		scoreFont = fontCache.font(Font.BOLD, 24, dimensionProvider);
		turnNumberFont = fontCache.font(Font.BOLD, 22, dimensionProvider);
		turnTextFont = fontCache.font(Font.BOLD, 14, dimensionProvider);

		spectatorFont = fontCache.font(Font.BOLD, 14, dimensionProvider);

		Game game = getClient().getGame();
		ClientData clientData = getClient().getClientData();
		if (!fRefreshNecessary) {
			fRefreshNecessary = ((fTurnHome != game.getTurnDataHome().getTurnNr())
				|| (fTurnAway != game.getTurnDataAway().getTurnNr()) || (fHalf != game.getHalf()));
		}
		if (!fRefreshNecessary) {
			fRefreshNecessary = ((fScoreHome != game.getGameResult().getTeamResultHome().getScore())
				|| (fScoreAway != game.getGameResult().getTeamResultAway().getScore()));
		}
		if (!fRefreshNecessary) {
			fRefreshNecessary = (spectatorCount != clientData.getSpectatorCount());
		}
		if (!fRefreshNecessary) {
			fRefreshNecessary = !spectators.equals(clientData.getSpectators());
		}
		if (!fRefreshNecessary) {
			fRefreshNecessary = (fWeather != game.getFieldModel().getWeather());
		}
		if (!fRefreshNecessary) {
			fRefreshNecessary = (fCoachBannedHome != game.getTurnDataHome().isCoachBanned())
				|| (fCoachBannedAway != game.getTurnDataAway().isCoachBanned());
		}
		if (!fRefreshNecessary) {
			fRefreshNecessary = (fCheeringFansBlockAssistHome != game.getTurnDataHome().getCheeringFansBlockAssist())
				|| (fCheeringFansBlockAssistAway != game.getTurnDataAway().getCheeringFansBlockAssist());
		}

		if (fRefreshNecessary) {
			fTurnHome = game.getTurnDataHome().getTurnNr();
			fTurnAway = game.getTurnDataAway().getTurnNr();
			fHalf = game.getHalf();
			fScoreHome = game.getGameResult().getTeamResultHome().getScore();
			fScoreAway = game.getGameResult().getTeamResultAway().getScore();
			spectatorCount = clientData.getSpectatorCount();
			fWeather = game.getFieldModel().getWeather();
			fCoachBannedHome = game.getTurnDataHome().isCoachBanned();
			fCoachBannedAway = game.getTurnDataAway().isCoachBanned();
			fCheeringFansBlockAssistHome = game.getTurnDataHome().getCheeringFansBlockAssist();
			fCheeringFansBlockAssistAway = game.getTurnDataAway().getCheeringFansBlockAssist();

			// TEMPORARY - Scorebar layout testing
			spectatorCount = 35;
			fCoachBannedHome = true;
			fCoachBannedAway = true;
			fCheeringFansBlockAssistHome = 3;
			fCheeringFansBlockAssistAway = 3;
			fScoreHome = 12;
			fScoreAway = 10;
			fWeather = Weather.NICE;

			spectators.clear();
			spectators.addAll(clientData.getSpectators());
			UtilClientGraphics.clearImage(fImage);
			drawTurn();
			drawScore();
			drawSpectators();
			drawWeather();
			drawBannedCoaches();
			drawCheeringFansBlockAssist();
			repaint();
			fRefreshNecessary = false;
		}
	}

	protected void paintComponent(Graphics pGraphics) {
		pGraphics.drawImage(fImage, 0, 0, null);
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	public String getToolTipText(MouseEvent pMouseEvent) {
		String toolTip = null;
		Game game = getClient().getGame();
		GameMechanic mechanic = (GameMechanic) game.getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.GAME.name());
		FieldModel fieldModel = game.getFieldModel();
		if ((fWeather != null) && weatherLocation.contains(pMouseEvent.getPoint())) {
			toolTip = "<html><b>" + fieldModel.getWeather().getName() + "</b><br>" +
				mechanic.weatherDescription(fWeather) + "</html>";
		}
		if ((spectatorCount > 0) && spectatorLocation.contains(pMouseEvent.getPoint())) {
			String coaches = spectators.stream().sorted().map(coach -> "<br/> - " + coach).collect(Collectors.joining(""));
			toolTip = "<html>" + spectatorCount +
				((spectatorCount == 1) ? " spectator is watching the game:" : " spectators are watching the game:") + coaches +
				"</html>";
		}
		if ((fCheeringFansBlockAssistHome > 0) && cheeringFansHome.contains(pMouseEvent.getPoint())) {
			toolTip = "<html><b>Cheering Fans</b><br>" +
				game.getTeamHome().getName() + " gains +" + fCheeringFansBlockAssistHome +
				" offensive assist" + (fCheeringFansBlockAssistHome > 1 ? "s" : "") +
				" on the first block in their next turn.</html>";
		}
		if ((fCheeringFansBlockAssistAway > 0) && cheeringFansAway.contains(pMouseEvent.getPoint())) {
			toolTip = "<html><b>Cheering Fans</b><br>" +
				game.getTeamAway().getName() + " gains +" + fCheeringFansBlockAssistAway +
				" offensive assist" + (fCheeringFansBlockAssistAway > 1 ? "s" : "") +
				" on the first block in their next turn.</html>";
		}
		return toolTip;
	}

	public void mouseMoved(MouseEvent pMouseEvent) {
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);
	}

	public void mouseDragged(MouseEvent pMouseEvent) {
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);
	}
}
