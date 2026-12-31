package com.fumbbl.ffb.client.ui;

import com.fumbbl.ffb.CardEffect;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.InjuryAttribute;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.PlayerType;
import com.fumbbl.ffb.SeriousInjury;
import com.fumbbl.ffb.SkillCategory;
import com.fumbbl.ffb.client.ClientData;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.IconCache;
import com.fumbbl.ffb.client.PlayerIconFactory;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.util.UtilClientGraphics;
import com.fumbbl.ffb.inducement.Card;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.mechanics.SkillMechanic;
import com.fumbbl.ffb.mechanics.StatsDrawingModifier;
import com.fumbbl.ffb.mechanics.StatsMechanic;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Keyword;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.PlayerResult;
import com.fumbbl.ffb.model.Position;
import com.fumbbl.ffb.model.property.NamedProperties;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.model.skill.SkillDisplayInfo;
import com.fumbbl.ffb.util.ArrayTool;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.util.UtilCards;

import javax.swing.JPanel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author Kalimar
 */
public class PlayerDetailComponent extends JPanel {

	private final FontCache fontCache;
	private Font nameFont;
	private Font statFont;
	private Font positionFont;
	private Font sppFont;
	private Font skillFont;

	private static final int _DISPLAY_NONE = 0;
	private static final int _DISPLAY_ACTING_PLAYER = 1;
	private static final int _DISPLAY_DEFENDING_PLAYER = 2;
	private static final int _DISPLAY_SELECTED_PLAYER = 3;
	public static final int LINE_LENGTH = 19;

	private final SideBarComponent fSideBar;
	private Player<?> fPlayer;
	private BufferedImage fImage;
	private boolean fRefreshNecessary;

	private Dimension size;
	private Rectangle movementBounds;
	private Rectangle strengthBounds;
	private Rectangle agilityBounds;
	private Rectangle passingBounds;
	private Rectangle armourBounds;
	private final DimensionProvider dimensionProvider;
	private Font skillUsedFont;

	public PlayerDetailComponent(SideBarComponent pSideBar, DimensionProvider dimensionProvider, FontCache fontCache) {
		fSideBar = pSideBar;
		this.fontCache = fontCache;
		fRefreshNecessary = true;
		this.dimensionProvider = dimensionProvider;
		setOpaque(false);
	}

	public void initLayout() {
		Dimension preferredSize = dimensionProvider.dimension(Component.PLAYER_DETAIL);

		setLayout(null);
		setMinimumSize(preferredSize);
		setPreferredSize(preferredSize);
		setMaximumSize(new Dimension(Integer.MAX_VALUE, preferredSize.height));
	}

	public void initGraphics() {
		size = getSize();
		fImage = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		fRefreshNecessary = true;

		// The original overlay has an extra pixel between AG and PA
		// to preserve equal outer margins.
		movementBounds = statBounds(5);
		strengthBounds = statBounds(33);
		agilityBounds = statBounds(61);
		passingBounds = statBounds(90);
		armourBounds = statBounds(118);
	}

	private Rectangle statBounds(int x) {
		Rectangle reference = new Rectangle(x, 192, 22, 14);

		Dimension overlay = Component.PLAYER_DETAIL_OVERLAY.dimension(dimensionProvider.getLayout());

		double scaleX = (double) size.width / overlay.width;
		double scaleY = (double) size.height / overlay.height;

		int left = (int) Math.round(reference.getMinX() * scaleX);
		int top = (int) Math.round(reference.getMinY() * scaleY);
		int right = (int) Math.round(reference.getMaxX() * scaleX);
		int bottom = (int) Math.round(reference.getMaxY() * scaleY);

		return new Rectangle(left, top, right - left, bottom - top);
	}

	private void drawPlayerOverlay() {
		Graphics2D g2d = fImage.createGraphics();
		GraphicsEnhancer.applyAAHints(g2d);

		IconCache iconCache = getSideBar().getClient().getUserInterface().getIconCache();

		String swapSetting = fSideBar.getClient().getProperty(CommonProperty.SETTING_SWAP_TEAM_COLORS);
		boolean swapColors = IClientPropertyValue.SETTING_SWAP_TEAM_COLORS_ON.equals(swapSetting);

		Game game = getSideBar().getClient().getGame();
		boolean homePlayer = (fPlayer.getTeam() == null) || game.getTeamHome().hasPlayer(fPlayer);

		String property = homePlayer != swapColors
				? IIconProperty.SIDEBAR_OVERLAY_PLAYER_DETAIL_RED
				: IIconProperty.SIDEBAR_OVERLAY_PLAYER_DETAIL_BLUE;

		BufferedImage overlay = iconCache.getIconByProperty(property, dimensionProvider);
		g2d.drawImage(overlay, 0, 0, size.width, size.height, null);

		g2d.dispose();
	}

	private void drawPlayerName() {
		if (fPlayer != null) {
			int x = 3, y = 1;
			Graphics2D g2d = fImage.createGraphics();
			g2d.setFont(nameFont);
			GraphicsEnhancer.applyAAHints(g2d);
			FontMetrics fontMetrics = g2d.getFontMetrics();
			final AttributedString attStr = new AttributedString(getPlayer().getName());
			attStr.addAttribute(TextAttribute.FONT, g2d.getFont());
			final LineBreakMeasurer measurer = new LineBreakMeasurer(attStr.getIterator(),
					new FontRenderContext(null, false, true));
			TextLayout layoutLine1 = measurer.nextLayout(size.width - (2 * x));
			if (layoutLine1 != null) {
				int yLine1 = y + fontMetrics.getHeight() - fontMetrics.getDescent();
				int yLine2 = yLine1 + fontMetrics.getHeight() - 1;
				TextLayout layoutLine2 = measurer.nextLayout(size.width - (2 * x));
				if (layoutLine2 != null) {
					drawShadowedLayout(g2d, layoutLine1, x, yLine1);
					drawShadowedLayout(g2d, layoutLine2, x, yLine2);
				} else {
					drawShadowedLayout(g2d, layoutLine1, x, yLine2);
				}
			}
		}
	}

	private void drawPlayerPortraitAndPosition() {
		if (fPlayer != null) {
			Dimension offset = dimensionProvider.dimension(Component.PLAYER_PORTRAIT_OFFSET);
			int x = offset.width, y = offset.height;
			Graphics2D g2d = fImage.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			String portraitUrl = PlayerIconFactory.getPortraitUrl(getPlayer());
			IconCache iconCache = getSideBar().getClient().getUserInterface().getIconCache();
			StringBuilder positionName = new StringBuilder();
			if (getPlayer() != null) {
				if (getPlayer().getPlayerType() == PlayerType.STAR) {
					positionName.append("Star Player");
				} else if (StringTool.isProvided(getPlayer().getPosition().getDisplayName())) {
					positionName.append(getPlayer().getPosition().getDisplayName());
				} else {
					positionName.append(getPlayer().getPosition().getName());
				}
				positionName.append(" #").append(getPlayer().getNr());
			}
			String positionNameString = positionName.toString();
			String keywords = "(" + getPlayer().getPosition().getKeywords().stream()
					.sorted().map(Keyword::getDisplayName).collect(Collectors.joining(", ")) + ")";
			g2d.setFont(positionFont);
			GraphicsEnhancer.applyAAHints(g2d);
			FontMetrics metrics = g2d.getFontMetrics();
			BufferedImage playerPortrait = iconCache.getIconByUrl(portraitUrl, dimensionProvider);
			BufferedImage portraitBackground = iconCache.getIconByProperty(IIconProperty.SIDEBAR_BACKGROUND_PLAYER_PORTRAIT,
					dimensionProvider);
			if (playerPortrait != null) {
				drawPortrait(x, y, g2d, playerPortrait);
			} else {
				drawPortrait(x - 1, y + 1, g2d, portraitBackground);
			}
			Dimension portraitDimension = dimensionProvider.dimension(Component.PLAYER_PORTRAIT);
			g2d.rotate(-Math.PI / 2.0);
			g2d.setColor(Color.BLACK);
			g2d.drawString(positionNameString, -(y + portraitDimension.height - 4), portraitDimension.width + x);
			g2d.drawString(keywords, -(y + portraitDimension.height - 4),
					portraitDimension.width + metrics.getHeight() + x);
			g2d.setColor(Color.WHITE);
			g2d.drawString(positionNameString, -(y + portraitDimension.height - 5), portraitDimension.width + x - 1);
			g2d.drawString(keywords, -(y + portraitDimension.height - 5),
					portraitDimension.width + metrics.getHeight() + x - 1);
			g2d.dispose();
		}
	}

	private void drawPortrait(int x, int y, Graphics2D g2d, BufferedImage playerPortrait) {
		Dimension portraitDimension = dimensionProvider.dimension(Component.PLAYER_PORTRAIT);
		int canvasWidth = portraitDimension.width;
		int canvasHeight = portraitDimension.height;
		int portraitWidth = playerPortrait.getWidth();
		int portraitHeight = playerPortrait.getHeight();

		if (portraitWidth != canvasWidth || portraitHeight != canvasHeight) {
			// Scale portrait to fit both width and height

			float scale = Math.max(
					(float) portraitWidth / (float) canvasWidth,
					(float) portraitHeight / (float) canvasHeight);

			portraitWidth = (int) Math.floor(portraitWidth / scale);
			portraitHeight = (int) Math.floor(portraitHeight / scale);
		}

		int originX = (canvasWidth - portraitWidth) / 2;
		int originY = (canvasHeight - portraitHeight) / 2;

		g2d.drawImage(playerPortrait, x + originX, y + originY, portraitWidth, portraitHeight, null);
	}

	private void drawPlayerStats() {

		if (fPlayer != null) {

			Graphics2D g2d = fImage.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			Game game = getSideBar().getClient().getGame();
			StatsMechanic mechanic = (StatsMechanic) game.getRules().getFactory(FactoryType.Factory.MECHANIC)
					.forName(Mechanic.Type.STAT.name());

			boolean moveIsRed = false;
			int movement = getPlayer().getMovementWithModifiers(game);
			int moveLeft = movement;
			int strength = getPlayer().getStrengthWithModifiers(game);
			int agility = getPlayer().getAgilityWithModifiers(game);
			int armour = getPlayer().getArmourWithModifiers(game);
			ActingPlayer actingPlayer = getSideBar().getClient().getGame().getActingPlayer();
			if (fPlayer == actingPlayer.getPlayer()) {
				moveLeft -= actingPlayer.getCurrentMove();
				if (actingPlayer.isGoingForIt() && (moveLeft <= 0)) {
					moveIsRed = true;
					moveLeft = 2 + moveLeft;
					if (getPlayer().hasSkillProperty(NamedProperties.canMakeAnExtraGfi)) {
						moveLeft++;
					}

					if (UtilCards.hasUnusedSkillWithProperty(actingPlayer, NamedProperties.canMakeAnExtraGfiOnce)) {
						moveLeft++;
					}
				}
			}

			Player<?> player = getPlayer();
			Position position = player.getPosition();
			int movementModifier = movement - position.getMovement();
			drawStatBox(g2d, movementBounds, moveLeft, moveIsRed, StatsDrawingModifier.positiveImproves(movementModifier));

			int strengthModifier = strength - position.getStrength();
			drawStatBox(g2d, strengthBounds, strength, false, StatsDrawingModifier.positiveImproves(strengthModifier));

			int agilityModifier = agility - position.getAgility();
			drawStatBox(g2d, agilityBounds, agility, false, mechanic.agilityModifier(agilityModifier), mechanic.statSuffix());

			if (mechanic.drawPassing()) {
				int passing = getPlayer().getPassingWithModifiers(game);
				int passingModifier = passing - position.getPassing();
				drawStatBox(g2d, passingBounds, passing, false, StatsDrawingModifier.positiveImpairs(passingModifier),
						mechanic.statSuffix());
			}

			int armourModifier = armour - position.getArmour();
			drawStatBox(g2d, armourBounds, armour, false, StatsDrawingModifier.positiveImproves(armourModifier),
					mechanic.statSuffix());

			g2d.dispose();

		}

	}

	private int findNigglings() {
		int decreases = 0;
		if (getPlayer() != null) {
			for (SeriousInjury injury : getPlayer().getLastingInjuries()) {
				if (InjuryAttribute.NI == injury.getInjuryAttribute()) {
					decreases++;
				}
			}
			Game game = getSideBar().getClient().getGame();
			PlayerResult playerResult = game.getGameResult().getPlayerResult(getPlayer());
			if ((playerResult != null) && ((playerResult.getSeriousInjury() != null)
					&& (InjuryAttribute.NI == playerResult.getSeriousInjury().getInjuryAttribute())
					|| ((playerResult.getSeriousInjuryDecay() != null)
							&& (InjuryAttribute.NI == playerResult.getSeriousInjuryDecay().getInjuryAttribute())))) {
				decreases++;
			}
		}
		return decreases;
	}

	private void drawNigglingInjuries() {
		int nigglingInjuries = findNigglings();
		if (nigglingInjuries > 0) {
			Graphics2D g2d = fImage.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			double scale = dimensionProvider.effectiveScale();
			g2d.scale(scale, scale);
			int x = 9;
			int y = 36;
			for (int i = 0; i < nigglingInjuries; i++) {
				g2d.setColor(Color.BLACK);
				g2d.fillOval(x + (i * 12) + 1, y + 1, 10, 10);
				g2d.setColor(Color.WHITE);
				g2d.fillOval(x + (i * 12), y, 10, 10);
				g2d.setColor(Color.RED);
				g2d.fillOval(x + (i * 12) + 1, y + 1, 8, 8);
			}
			g2d.dispose();
		}
	}

	private void drawCardOnPlayer() {
		Game game = getSideBar().getClient().getGame();
		if (ArrayTool.isProvided(game.getFieldModel().getCards(getPlayer()))) {
			Graphics2D g2d = fImage.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			IconCache iconCache = getSideBar().getClient().getUserInterface().getIconCache();
			BufferedImage overlayCard = iconCache.getIconByProperty(IIconProperty.SIDEBAR_OVERLAY_PLAYER_CARD,
					dimensionProvider);
			g2d.drawImage(overlayCard, dimensionProvider.scale(76), dimensionProvider.scale(36), null);
			g2d.dispose();
		}
	}

	private void drawPlayerSpps() {
		if (fPlayer != null) {
			Dimension offset = dimensionProvider.dimension(Component.PLAYER_SPP_OFFSET);
			int x = offset.width, y = offset.height;
			Graphics2D g2d = fImage.createGraphics();
			g2d.setFont(sppFont);
			GraphicsEnhancer.applyAAHints(g2d);
			FontMetrics metrics = g2d.getFontMetrics();
			Game game = getSideBar().getClient().getGame();
			SkillMechanic mechanic = (SkillMechanic) game.getFactory(FactoryType.Factory.MECHANIC)
					.forName(Mechanic.Type.SKILL.name());

			PlayerResult playerResult = game.getGameResult().getPlayerResult(getPlayer());
			StringBuilder sppInfo = new StringBuilder();
			if ((playerResult != null) && (getPlayer() != null)) {
				if (getPlayer().getPlayerType() == PlayerType.STAR) {
					Position position = getPlayer().getPosition();
					sppInfo.append(StringTool.formatThousands(position.getCost())).append(" gold");
				} else {
					int oldSpps = playerResult.getCurrentSpps();
					int newSpps = playerResult.totalEarnedSpps();
					sppInfo.append(oldSpps);
					if (newSpps > 0) {
						sppInfo.append("+").append(newSpps);
					}
					sppInfo.append(" ").append(mechanic.calculatePlayerLevel(game, getPlayer()));
				}
			}
			g2d.setColor(Color.BLACK);
			g2d.drawString(sppInfo.toString(), x, y + metrics.getAscent());
			g2d.dispose();
		}
	}

	private void drawPlayerSkills() {
		if (fPlayer != null) {
			Dimension offset = dimensionProvider.dimension(Component.PLAYER_SKILL_OFFSET);
			int x = offset.width, y = offset.height;
			Graphics2D g2d = fImage.createGraphics();
			GraphicsEnhancer.applyAAHints(g2d);
			Game game = getSideBar().getClient().getGame();
			ActingPlayer actingPlayer = game.getActingPlayer();
			PlayerState playerState = game.getFieldModel().getPlayerState(getPlayer());
			Set<String> modifications = new LinkedHashSet<>();
			Set<String> acquiredSkills = new LinkedHashSet<>();
			Set<String> rosterSkills = new LinkedHashSet<>();
			Set<String> usedSkills = new HashSet<>();
			for (SkillDisplayInfo skillInfo : getPlayer().skillInfos()) {
				if ((SkillCategory.STAT_INCREASE != skillInfo.getSkill().getCategory())
						&& (SkillCategory.STAT_DECREASE != skillInfo.getSkill().getCategory())) {
					switch (skillInfo.getCategory()) {
						case PLAYER:
							acquiredSkills.add(skillInfo.getInfo());
							break;
						case ROSTER:
							rosterSkills.add(skillInfo.getInfo());
							break;
						case TEMPORARY:
							modifications.add(skillInfo.getInfo());
							break;
					}
				}
				Skill unusedProSkill = getPlayer().getSkillWithProperty(NamedProperties.canRerollOncePerTurn);
				if (((getPlayer() == actingPlayer.getPlayer()) && actingPlayer.isSkillUsed(skillInfo.getSkill()))
						|| ((skillInfo.getSkill() == unusedProSkill) && playerState.hasUsedPro()) ||
						getPlayer().isUsed(skillInfo.getSkill())) {
					usedSkills.add(skillInfo.getInfo());
				}
			}
			for (Card card : game.getFieldModel().getCards(getPlayer())) {
				modifications.add(card.getShortName());
			}
			for (CardEffect cardEffect : game.getFieldModel().getCardEffects(getPlayer())) {
				modifications.add(cardEffect.getName());
			}
			modifications.addAll(
					getPlayer().getEnhancementSources().stream().sorted(Comparator.naturalOrder()).collect(Collectors.toList()));

			acquiredSkills.removeAll(modifications);
			rosterSkills.removeAll(modifications);

			int height = 0;
			if (!modifications.isEmpty()) {
				g2d.setColor(new Color(220, 0, 0));
				height += drawPlayerSkills(g2d, x, y + height, modifications, usedSkills) + 2;
			}

			if (!acquiredSkills.isEmpty()) {
				g2d.setColor(new Color(0, 96, 0));
				height += drawPlayerSkills(g2d, x, y + height, acquiredSkills, usedSkills) + 2;
			}
			g2d.setColor(Color.BLACK);
			drawPlayerSkills(g2d, x, y + height, rosterSkills, usedSkills);
			g2d.dispose();
		}
	}

	private int drawPlayerSkills(Graphics2D pG2d, int pX, int pY, Set<String> pSkills, Set<String> pUsedSkills) {
		int height = 0;
		if ((pSkills != null) && (!pSkills.isEmpty())) {
			int yPos = pY;
			for (String skill : pSkills) {
				if (pUsedSkills.contains(skill)) {
					pG2d.setFont(skillUsedFont);
				} else {
					pG2d.setFont(skillFont);
				}
				GraphicsEnhancer.applyAAHints(pG2d);
				FontMetrics metrics = pG2d.getFontMetrics();
				for (String part : splitSkill(skill)) {
					height += metrics.getHeight();
					if (yPos > pY) {
						yPos += metrics.getHeight();
					} else {
						yPos += metrics.getAscent();
					}
					pG2d.drawString(part, pX, yPos);
				}
			}
		}
		return height;
	}

	private List<String> splitSkill(String skill) {
		List<String> parts = new ArrayList<>();
		boolean isShort = StringTool.isProvided(skill) && skill.length() <= LINE_LENGTH;
		if (isShort) {
			parts.add(skill);
			return parts;
		}

		String[] words = skill.split(" ");

		StringBuilder line = new StringBuilder(LINE_LENGTH);

		for (String word : words) {
			if (line.length() + word.length() > LINE_LENGTH && !line.toString().trim().isEmpty()) {
				addPart(parts, line);
				line = new StringBuilder(LINE_LENGTH);
			}
			line.append(word).append(" ");

		}

		if (!line.toString().trim().isEmpty()) {
			addPart(parts, line);
		}

		return parts;
	}

	private void addPart(List<String> parts, StringBuilder line) {
		parts.add((parts.isEmpty() ? "" : "  ") + line.toString().trim());
	}

	private void drawStatBox(Graphics2D pG2d, Rectangle bounds, int pValue, boolean pStatIsRed,
			StatsDrawingModifier modifier) {
		drawStatBox(pG2d, bounds, pValue, pStatIsRed, modifier, "");
	}

	private void drawStatBox(Graphics2D pG2d, Rectangle bounds, int pValue, boolean pStatIsRed,
			StatsDrawingModifier modifier, String suffix) {
		if (fPlayer != null) {
			int left = bounds.x;
			int right = bounds.x + bounds.width;
			int top = bounds.y;
			int bottom = bounds.y + bounds.height;

			pG2d.setColor(Color.BLACK);
			pG2d.setFont(statFont);
			GraphicsEnhancer.applyAAHints(pG2d);
			if (modifier.isImprovement()) {
				pG2d.setColor(Color.GREEN);
				if (modifier.getAbsoluteModifier() > 1) {
					pG2d.fill(bounds);
				} else {
					pG2d.fillPolygon(new int[] { left, left, right },
							new int[] { top, bottom, bottom }, 3);
				}
			}
			if (modifier.isImpairment()) {
				pG2d.setColor(Color.RED);
				if (modifier.getAbsoluteModifier() > 1) {
					pG2d.fill(bounds);
				} else {
					pG2d.fillPolygon(new int[] { left, right, right },
							new int[] { top, top, bottom }, 3);
				}
			}

			Color statColor = pStatIsRed ? (modifier.isImpairment() ? Color.cyan : Color.RED) : Color.BLACK;
			String statText = pValue == 0 ? "-" : pValue + suffix;
			drawCenteredText(pG2d, bounds, statColor, statText);
		}
	}

	private void drawCenteredText(Graphics2D pG2d, Rectangle bounds, Color pColor, String pText) {
		TextLayout layout = new TextLayout(pText, pG2d.getFont(), pG2d.getFontRenderContext());
		Rectangle2D textBounds = layout.getBounds();

		float x = (float) (bounds.getCenterX() - textBounds.getCenterX());
		float y = (float) (bounds.getCenterY() - textBounds.getCenterY());

		pG2d.setColor(pColor);
		layout.draw(pG2d, x, y);
	}

	private void drawShadowedLayout(Graphics2D pG2d, TextLayout pTextLayout, int pX, int pY) {
		pG2d.setColor(Color.BLACK);
		pTextLayout.draw(pG2d, pX + 1, pY + 1);
		pG2d.setColor(Color.WHITE);
		pTextLayout.draw(pG2d, pX, pY);
	}

	public void refresh() {
		nameFont = fontCache.font(Font.PLAIN, 12, dimensionProvider);
		statFont = fontCache.font(Font.BOLD, 13, dimensionProvider);
		positionFont = fontCache.font(Font.PLAIN, 11, dimensionProvider);
		sppFont = fontCache.font(Font.BOLD, 11, dimensionProvider);
		skillFont = fontCache.font(Font.BOLD, 11, dimensionProvider);
		skillUsedFont = fontCache.font(Font.ITALIC + Font.BOLD, 11, dimensionProvider);

		ClientData clientData = getSideBar().getClient().getClientData();
		int displayMode = findDisplayMode();
		if (!fRefreshNecessary) {
			fRefreshNecessary = (getDisplayedPlayer(displayMode) != getPlayer());
			if ((displayMode == _DISPLAY_ACTING_PLAYER) && clientData.isActingPlayerUpdated()) {
				fRefreshNecessary = true;
				clientData.setActingPlayerUpdated(false);
			}
		}
		if (fRefreshNecessary) {
			fPlayer = getDisplayedPlayer(displayMode);
			UtilClientGraphics.clearImage(fImage);
			if (fPlayer != null) {
				drawPlayerOverlay();
				drawPlayerName();
				drawPlayerPortraitAndPosition();
				drawPlayerStats();
				drawNigglingInjuries();
				drawCardOnPlayer();
				drawPlayerSpps();
				drawPlayerSkills();
			}
			repaint();
		}
	}

	protected void paintComponent(Graphics pGraphics) {
		pGraphics.drawImage(fImage, 0, 0, null);
	}

	public Player<?> getPlayer() {
		return fPlayer;
	}

	public void setPlayer(Player<?> pPlayer) {
		fPlayer = pPlayer;
	}

	public SideBarComponent getSideBar() {
		return fSideBar;
	}

	private int findDisplayMode() {
		int displayMode = _DISPLAY_NONE;
		if (!getSideBar().isBoxOpen()) {
			Game game = getSideBar().getClient().getGame();
			ClientData clientData = getSideBar().getClient().getClientData();
			UserInterface userInterface = getSideBar().getClient().getUserInterface();
			SideBarComponent otherSideBar = getSideBar().isHomeSide() ? userInterface.getSideBarAway()
					: userInterface.getSideBarHome();
			if (otherSideBar.isBoxOpen()) {
				displayMode = _DISPLAY_SELECTED_PLAYER;
				if ((clientData.getSelectedPlayer() == null) && (game.getActingPlayer().getPlayer() != null)) {
					displayMode = _DISPLAY_ACTING_PLAYER;
				}
			} else {
				if (getSideBar().isHomeSide() == game.isHomePlaying()) {
					displayMode = _DISPLAY_ACTING_PLAYER;
				} else {
					displayMode = _DISPLAY_SELECTED_PLAYER;
					if ((clientData.getSelectedPlayer() == null) && (game.getDefender() != null)) {
						displayMode = _DISPLAY_DEFENDING_PLAYER;
					}
				}
			}
		}
		return displayMode;
	}

	private Player<?> getDisplayedPlayer(int pDisplayMode) {
		Player<?> displayedPlayer = null;
		Game game = getSideBar().getClient().getGame();
		ClientData clientData = getSideBar().getClient().getClientData();
		switch (pDisplayMode) {
			case _DISPLAY_ACTING_PLAYER:
				displayedPlayer = game.getActingPlayer().getPlayer();
				break;
			case _DISPLAY_DEFENDING_PLAYER:
				displayedPlayer = game.getDefender();
				break;
			case _DISPLAY_SELECTED_PLAYER:
				displayedPlayer = clientData.getSelectedPlayer();
				break;
			default:
				break;
		}
		return displayedPlayer;
	}

}
