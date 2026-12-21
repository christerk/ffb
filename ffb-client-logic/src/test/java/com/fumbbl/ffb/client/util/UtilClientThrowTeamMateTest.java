package com.fumbbl.ffb.client.util;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.DiceDecoration;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.MoveSquare;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.PushbackSquare;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FieldComponent;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.PlayerIconFactory;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.layer.FieldLayerOverPlayers;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UtilClientThrowTeamMateTest {

	private static final FieldCoordinate THROWER = new FieldCoordinate(5, 7);
	private static final FieldCoordinate START = new FieldCoordinate(10, 7);
	private static final FieldCoordinate NEXT = new FieldCoordinate(10, 6);

	private FantasyFootballClient client;
	private Game game;
	private FieldModel fieldModel;
	private Player<?> thrownPlayer;
	private PitchDimensionProvider pitchDimensionProvider;
	private FieldLayerOverPlayers layer;

	@BeforeEach
	void setUp() {
		setUp(ClientLayout.LANDSCAPE, 1);
	}

	private void setUp(ClientLayout layout, double scale) {
		client = mock(FantasyFootballClient.class);
		game = mock(Game.class);
		fieldModel = mock(FieldModel.class);
		thrownPlayer = mock(Player.class);
		UserInterface userInterface = mock(UserInterface.class);
		FieldComponent fieldComponent = mock(FieldComponent.class);
		PlayerIconFactory playerIconFactory = mock(PlayerIconFactory.class);
		ActingPlayer actingPlayer = mock(ActingPlayer.class);
		Player<?> thrower = mock(Player.class);
		LayoutSettings layoutSettings = new LayoutSettings(layout, scale);
		pitchDimensionProvider = new PitchDimensionProvider(layoutSettings);

		when(client.getGame()).thenReturn(game);
		when(client.getMode()).thenReturn(ClientMode.PLAYER);
		when(client.getUserInterface()).thenReturn(userInterface);
		when(userInterface.getFieldComponent()).thenReturn(fieldComponent);
		when(userInterface.getPlayerIconFactory()).thenReturn(playerIconFactory);
		when(playerIconFactory.getBasicIcon(any(), any(), anyBoolean(), anyBoolean(), anyBoolean(), anyBoolean(), any()))
			.thenAnswer(invocation -> icon());
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(game.getTeamHome()).thenReturn(mock(Team.class));
		when(game.isHomePlaying()).thenReturn(true);
		when(game.getActingPlayer()).thenReturn(actingPlayer);
		when(actingPlayer.getPlayer()).thenAnswer(invocation -> thrower);
		when(game.getDefender()).thenAnswer(invocation -> thrownPlayer);
		when(fieldModel.getPlayerCoordinate(eq(thrower))).thenReturn(THROWER);
		givenState(PlayerState.IN_THE_AIR);

		layer = new FieldLayerOverPlayers(client, new UiDimensionProvider(layoutSettings), pitchDimensionProvider,
			mock(FontCache.class));
		layer.initLayout();
		when(fieldComponent.getLayerOverPlayers()).thenReturn(layer);
	}

	@Test
	void pickedUpPlayerIsDrawnInFullSizeOnTheThrower() {
		givenState(PlayerState.PICKED_UP);

		UtilClientThrowTeamMate.updateThrownPlayer(client);

		assertEquals(40, paintedArea().width);
		assertTrue(paintedArea().contains(square(THROWER)));
	}

	@Test
	void playerInTheAirIsNotDrawnWithoutScatterDialog() {
		givenDialog(new DialogSkillUseParameter("thrower", null, 0));

		UtilClientThrowTeamMate.updateThrownPlayer(client);

		assertNull(paintedArea());
	}

	@Test
	void scatteredPlayerFitsIntoTheSquareAndIsRemovedCompletelyForAllLayouts() {
		for (ClientLayout layout : ClientLayout.values()) {
			assertFitsAndIsRemoved(layout);
		}
	}

	private void assertFitsAndIsRemoved(ClientLayout layout) {
		for (double scale = LayoutSettings.MIN_SCALE_FACTOR; scale < LayoutSettings.MAX_SCALE_FACTOR; scale += 0.25) {
			setUp(layout, scale);
			givenScatterDialog(START);

			UtilClientThrowTeamMate.updateThrownPlayer(client);

			Rectangle square = square(START);
			square.grow(1, 1);
			assertTrue(square.contains(paintedArea()), layout + " " + scale + " " + square + " " + paintedArea());
			assertEquals((int) (pitchDimensionProvider.dimension(Component.MAX_ICON).width * 0.75), paintedArea().width);

			givenDialog(null);
			UtilClientThrowTeamMate.updateThrownPlayer(client);

			assertNull(paintedArea(), layout + " " + scale);
		}
	}

	@Test
	void scatteredPlayerMovesWithTheNextScatter() {
		givenScatterDialog(START);
		UtilClientThrowTeamMate.updateThrownPlayer(client);

		givenScatterDialog(NEXT);
		UtilClientThrowTeamMate.updateThrownPlayer(client);

		assertEquals(square(NEXT), paintedArea());
	}

	@Test
	void markerOfAScatterBackToThePreviousSquareIsKept() {
		givenScatterDialog(START);
		UtilClientThrowTeamMate.updateThrownPlayer(client);

		MoveSquare marker = new MoveSquare(START, 0, 0);
		when(fieldModel.getMoveSquare(START)).thenReturn(marker);
		layer.drawMoveSquare(marker);
		givenScatterDialog(NEXT);
		UtilClientThrowTeamMate.updateThrownPlayer(client);

		Rectangle square = square(START);
		assertEquals(FieldLayerOverPlayers.COLOR_MOVE_SQUARE.getAlpha(),
			new Color(layer.getImage().getRGB((int) square.getCenterX(), (int) square.getCenterY()), true).getAlpha(), 1);
	}

	@Test
	void scatteredPlayerCanBeDrawnAgainAfterTheLayerWasInitialized() {
		givenScatterDialog(START);
		UtilClientThrowTeamMate.updateThrownPlayer(client);
		when(fieldModel.getPushbackSquares()).thenReturn(new PushbackSquare[0]);
		when(fieldModel.getDiceDecorations()).thenReturn(new DiceDecoration[0]);
		when(fieldModel.getMoveSquares()).thenReturn(new MoveSquare[0]);

		layer.init();
		assertNull(paintedArea());
		UtilClientThrowTeamMate.updateThrownPlayer(client);

		assertEquals(square(START), paintedArea());
	}

	private void givenState(int base) {
		when(fieldModel.getPlayerState(any())).thenReturn(new PlayerState(base));
	}

	private void givenScatterDialog(FieldCoordinate coordinate) {
		givenDialog(new DialogSkillUseParameter("thrower", null, 0, null, null, null, true, null, null, coordinate));
	}

	private void givenDialog(IDialogParameter dialogParameter) {
		when(game.getDialogParameter()).thenReturn(dialogParameter);
	}

	private BufferedImage icon() {
		Dimension size = pitchDimensionProvider.dimension(Component.MAX_ICON);
		BufferedImage icon = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = icon.createGraphics();
		g2d.setColor(Color.RED);
		g2d.fillRect(0, 0, size.width, size.height);
		g2d.dispose();
		return icon;
	}

	private Rectangle square(FieldCoordinate coordinate) {
		Dimension position = pitchDimensionProvider.mapToLocal(coordinate);
		return new Rectangle(position.width, position.height, pitchDimensionProvider.fieldSquareSize(),
			pitchDimensionProvider.fieldSquareSize());
	}

	private Rectangle paintedArea() {
		BufferedImage image = layer.getImage();
		int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
		for (int i = 0; i < pixels.length; i++) {
			if (pixels[i] >>> 24 != 0) {
				int x = i % image.getWidth();
				int y = i / image.getWidth();
				minX = Math.min(minX, x);
				minY = Math.min(minY, y);
				maxX = Math.max(maxX, x);
				maxY = Math.max(maxY, y);
			}
		}
		return maxX < 0 ? null : new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
	}
}
