package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.CoordinateConverter;
import com.fumbbl.ffb.client.DugoutDimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.ReserveBoxViewport;
import com.fumbbl.ffb.client.SetupDragHitTester;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.layout.ClientLayoutManager.Area;
import com.fumbbl.ffb.client.ui.SideBarComponent;
import com.fumbbl.ffb.client.util.MarkerService;
import org.junit.jupiter.api.Test;

import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.EnumMap;

import static com.fumbbl.ffb.client.layout.ClientLayoutPanel.pixelBounds;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.AWAY_SIDEBAR;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.CHAT;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.FIELD;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.HOME_SIDEBAR;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.LOG;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.SCORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ClientLayoutManagerTest {

	private static final double SCALE_TOLERANCE = 0.002;
	private static final double PIXEL_TOLERANCE = 1.0;

	@Test
	void arrangesLandscapeAsGameAreaAboveBottomInfoArea() {
		ClientLayoutManager layout = defaultLayout(ClientLayout.LANDSCAPE);
		assertGameArea(layout);
		assertBottomInfoArea(layout, bounds(layout, FIELD));
	}

	@Test
	void arrangesPortraitAsGameAreaAboveBottomInfoArea() {
		ClientLayoutManager layout = defaultLayout(ClientLayout.PORTRAIT);
		assertGameArea(layout);
		Rectangle home = bounds(layout, HOME_SIDEBAR);
		Rectangle away = bounds(layout, AWAY_SIDEBAR);
		assertEquals(bounds(layout, FIELD).height, home.height);
		assertEquals(home.height, away.height);
		assertBottomInfoArea(layout, home.union(away));
	}

	@Test
	void arrangesSquareAsGameAreaBesideSideInfoArea() {
		ClientLayoutManager layout = defaultLayout(ClientLayout.SQUARE);
		assertGameArea(layout);

		Rectangle away = bounds(layout, AWAY_SIDEBAR);
		Rectangle log = bounds(layout, LOG);
		Rectangle score = bounds(layout, SCORE);
		Rectangle chat = bounds(layout, CHAT);

		assertEquals(away.getMaxX(), log.getMinX(), PIXEL_TOLERANCE);
		assertEquals(away.getMinY(), log.getMinY(), PIXEL_TOLERANCE);
		assertEquals(log.x, score.x);
		assertEquals(log.x, chat.x);
		assertEquals(log.width, score.width);
		assertEquals(log.width, chat.width);
		assertEquals(log.getMaxY(), score.getMinY(), PIXEL_TOLERANCE);
		assertEquals(score.getMaxY(), chat.getMinY(), PIXEL_TOLERANCE);
		assertEquals(away.getMaxY(), chat.getMaxY(), PIXEL_TOLERANCE);
	}

	@Test
	void arrangesWideAsGameAreaAboveBottomInfoArea() {
		ClientLayoutManager layout = defaultLayout(ClientLayout.WIDE);
		assertGameArea(layout);
		assertBottomInfoArea(layout, bounds(layout, FIELD));
	}

	@Test
	void narrowSquareViewportFitsTheSidebarSectionsWithinThePitchHeight() throws Exception {
		ClientLayoutManager layout = layout(ClientLayout.SQUARE, 1.0);
		Dimension defaults = layout.defaultContentSize();
		layout.resize(new Dimension(defaults.width * 3 / 4, defaults.height + 120));
		UiDimensionProvider dimensions = new UiDimensionProvider(ClientLayout.SQUARE, layout.runtimeGuiScale());

		SwingUtilities.invokeAndWait(() -> {
			FantasyFootballClient client = mock(FantasyFootballClient.class);
			for (Area area : new Area[] { HOME_SIDEBAR, AWAY_SIDEBAR }) {
				SideBarComponent sidebar = new SideBarComponent(client, area == HOME_SIDEBAR, dimensions,
						new DugoutDimensionProvider(dimensions), new StyleProvider(), new FontCache(), new MarkerService());
				sidebar.setBounds(bounds(layout, area));
				sidebar.initLayout();

				assertEquals(bounds(layout, FIELD).height, sidebar.getHeight(), PIXEL_TOLERANCE);
				Rectangle sidebarArea = new Rectangle(sidebar.getSize());
				for (Component section : sidebar.getComponents()) {
					if (!(section instanceof Box.Filler)) {
						assertTrue(sidebarArea.contains(section.getBounds()), section.getClass().getSimpleName());
						assertEquals(section.getPreferredSize().height, section.getHeight());
					}
				}
			}
		});
	}

	@Test
	void enlargingTheViewportGrowsBothGuiAndPitchAcrossAllLayouts() {
		for (ClientLayout orientation : ClientLayout.values()) {
			ClientLayoutManager layout = layout(orientation, 0.75);
			Dimension defaults = layout.defaultContentSize();
			layout.resize(defaults);
			double initialGuiScale = layout.runtimeGuiScale();
			double initialPitchScale = layout.pitchScale();
			int initialReserveWidth = pixelBounds(layout.homeReserveBoxBounds()).width;

			for (Dimension size : new Dimension[] {
					new Dimension(defaults.width + 320, defaults.height),
					new Dimension(defaults.width, defaults.height + 270)
			}) {
				layout.resize(size);
				assertEquals(initialGuiScale, layout.runtimeGuiScale(), SCALE_TOLERANCE, orientation.name());
				assertTrue(layout.pitchScale() + SCALE_TOLERANCE >= initialPitchScale, orientation.name());
				assertWithinViewport(layout);
			}

			layout.resize(new Dimension(2 * defaults.width, 2 * defaults.height));
			assertTrue(layout.runtimeGuiScale() > LayoutSettings.MAX_GUI_SCALE, orientation.name());
			assertTrue(layout.pitchScale() > initialPitchScale, orientation.name());
			assertTrue(pixelBounds(layout.homeReserveBoxBounds()).width > initialReserveWidth, orientation.name());
			assertEquals(0.75, layout.getSettings().getGuiScale());
			assertWithinViewport(layout);
		}
	}

	@Test
	void guiScaleChangesUsingTheSameViewport() {
		for (ClientLayout orientation : ClientLayout.values()) {
			ClientLayoutManager largeGui = layout(orientation, 1.0);
			Dimension viewport = largeGui.defaultContentSize();
			largeGui.resize(viewport);

			ClientLayoutManager smallGui = ClientLayoutManager.forSettings(largeGui.getSettings().withLayoutAndGuiScale(orientation, 0.5));
			smallGui.resize(viewport);
			assertEquals(viewport, smallGui.viewportSize());
			assertTrue(smallGui.runtimeGuiScale() < largeGui.runtimeGuiScale(), orientation.name());
			assertTrue(bounds(smallGui, HOME_SIDEBAR).width < bounds(largeGui, HOME_SIDEBAR).width, orientation.name());
			assertTrue(smallGui.pitchScale() + SCALE_TOLERANCE >= largeGui.pitchScale(), orientation.name());
			assertWithinViewport(smallGui);
		}
	}

	@Test
	void pitchFitsSmallViewportsBelowTheNominalMinimum() {
		for (ClientLayout orientation : ClientLayout.values()) {
			ClientLayoutManager layout = layout(orientation, 1.0);
			Dimension defaults = layout.defaultContentSize();
			layout.resize(new Dimension(defaults.width / 3, defaults.height / 3));

			assertTrue(layout.pitchScale() > 0.0 && layout.pitchScale() < 0.5, orientation.name());
			assertTrue(layout.runtimeGuiScale() > 0.0 && layout.runtimeGuiScale() < 0.5, orientation.name());
			assertEquals(1.0, layout.getSettings().getGuiScale());
			assertWithinViewport(layout);
		}
	}

	@Test
	void landscapeAndWideCenterTheRailsWithThePitchWhenTheBottomPanelsFitBetweenThem() {
		for (ClientLayout orientation : new ClientLayout[] { ClientLayout.LANDSCAPE, ClientLayout.WIDE }) {
			ClientLayoutManager layout = layout(orientation, 0.75);
			Dimension defaults = layout.defaultContentSize();
			Dimension viewport = new Dimension(defaults.width + 500, defaults.height);
			layout.resize(viewport);

			assertGameArea(layout);
			Rectangle home = bounds(layout, HOME_SIDEBAR);
			Rectangle away = bounds(layout, AWAY_SIDEBAR);
			assertTrue(home.x > 0);
			assertEquals(home.x, viewport.width - away.getMaxX(), PIXEL_TOLERANCE);
			assertEquals(home.x, pixelBounds(layout.homeReserveBoxBounds()).x);
			assertBottomInfoArea(layout, bounds(layout, FIELD));
		}
	}

	@Test
	void portraitAndSquareKeepTheRailsAgainstThePitchWhenTheViewportIsWide() {
		for (ClientLayout orientation : new ClientLayout[] { ClientLayout.PORTRAIT, ClientLayout.SQUARE }) {
			ClientLayoutManager layout = layout(orientation, 0.8);
			Dimension defaults = layout.defaultContentSize();
			layout.resize(new Dimension(defaults.width + 500, defaults.height));

			assertGameArea(layout);
			Rectangle field = bounds(layout, FIELD);
			assertEquals(field.height, bounds(layout, HOME_SIDEBAR).height);
			assertEquals(field.height, bounds(layout, AWAY_SIDEBAR).height);
		}
	}

	@Test
	void inputAndSetupDragFollowRenderedPitchThroughGuiAndViewportChanges() {
		for (ClientLayout orientation : ClientLayout.values()) {
			ClientLayoutManager initial = layout(orientation, 1.0);
			UiDimensionProvider dimensions = new UiDimensionProvider(orientation, initial.getSettings().getGuiScale());
			PitchViewport pitch = new PitchViewport(orientation);
			ReserveBoxViewport reserves = new ReserveBoxViewport(dimensions);
			CoordinateConverter input = new CoordinateConverter(pitch);
			SetupDragHitTester setup = new SetupDragHitTester(pitch, reserves);
			JPanel field = new JPanel();
			ClientLayoutPanel panel = new ClientLayoutPanel(field, new JPanel(), new JPanel(),
					new JPanel(), new JPanel(), new JPanel(), new JPanel());

			Dimension defaults = initial.defaultContentSize();
			Dimension enlarged = new Dimension(defaults.width + 253, defaults.height + 166);
			for (double guiScale : new double[] { 1.0, 0.65 }) {
				LayoutSettings settings = initial.getSettings().withLayoutAndGuiScale(orientation, guiScale);
				ClientLayoutManager layout = ClientLayoutManager.forSettings(settings);
				for (Dimension viewport : new Dimension[] { defaults, enlarged }) {
					layout.resize(viewport);
					Rectangle pitchBounds = bounds(layout, FIELD);
					Rectangle reserveBounds = pixelBounds(layout.homeReserveBoxBounds());
					dimensions.configure(orientation, layout.runtimeGuiScale());
					reserves.setViewportBounds(reserveBounds);
					pitch.configure(orientation, layout.pitchScale(), pitchBounds);
					panel.apply(layout, new Rectangle2D.Double());

					assertEquals(viewport, panel.getSize());
					assertEquals(pitchBounds, field.getBounds());

					FieldCoordinate coordinate = new FieldCoordinate(23, 11);
					Point screen = pitch.worldToScreen(coordinate, true);
					Point local = SwingUtilities.convertPoint(panel, screen, field);
					MouseEvent click = new MouseEvent(field, MouseEvent.MOUSE_PRESSED, 0, 0, local.x, local.y, 1, false);
					assertEquals(coordinate, input.getFieldCoordinate(click));
					assertEquals(coordinate, setup.toFieldCoordinate(screen, 0));
					assertNull(setup.toFieldCoordinate(new Point(field.getX() + field.getWidth(), screen.y), 0));
					assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
							setup.toFieldCoordinate(new Point(reserveBounds.x + 1, reserveBounds.y + 1), 0));
				}
			}
		}
	}

	@Test
	void landscapeSupportsBothManualPitchFittingPolicies() {
		ClientLayoutManager original = layout(ClientLayout.LANDSCAPE, 1.0);
		Dimension defaults = original.defaultContentSize();
		// Leave spare height so the original width limits the viewport scale.
		Dimension viewport = new Dimension(defaults.width, defaults.height + 100);
		original.resize(viewport);

		ClientLayoutManager preserved = ClientLayoutManager.forSettings(
				original.getSettings().withLayoutAndGuiScale(ClientLayout.LANDSCAPE, 0.75));
		int preservedWidth = preserved.prepareGuiScaleChange(original, viewport);
		assertTrue(preservedWidth < viewport.width);
		preserved.resize(new Dimension(preservedWidth, viewport.height));
		assertEquals(original.viewportScale(), preserved.viewportScale(), SCALE_TOLERANCE);
		assertEquals(bounds(original, FIELD).width, bounds(preserved, FIELD).width, PIXEL_TOLERANCE);
		assertEquals(bounds(original, FIELD).height, bounds(preserved, FIELD).height, PIXEL_TOLERANCE);
		assertTrue(bounds(preserved, HOME_SIDEBAR).width < bounds(original, HOME_SIDEBAR).width);
		assertTrue(bounds(preserved, LOG).height > bounds(original, LOG).height);

		ClientLayoutManager expanded = ClientLayoutManager.forSettings(new LayoutSettings(ClientLayout.LANDSCAPE, 0.75,
				new EnumMap<>(ClientLayout.class), false, true, true));
		assertEquals(viewport.width, expanded.prepareGuiScaleChange(original, viewport));
		expanded.resize(viewport);
		assertEquals(original.viewportScale(), expanded.viewportScale(), SCALE_TOLERANCE);
		assertTrue(bounds(expanded, FIELD).height > bounds(preserved, FIELD).height);
		assertTrue(bounds(expanded, LOG).height < bounds(preserved, LOG).height);

		ClientLayoutManager restored = ClientLayoutManager.forSettings(
				expanded.getSettings().withLayoutAndGuiScale(ClientLayout.LANDSCAPE, 1.0));
		assertEquals(viewport.width, restored.prepareGuiScaleChange(expanded, viewport));
		restored.resize(viewport);
		assertEquals(bounds(original, FIELD).getSize(), bounds(restored, FIELD).getSize());
	}

	@Test
	void landscapeDividerDragPreservesViewportScale() {
		for (boolean preservePitchSize : new boolean[] { true, false }) {
			ClientLayoutManager layout = ClientLayoutManager.forSettings(new LayoutSettings(ClientLayout.LANDSCAPE, 0.75,
					new EnumMap<>(ClientLayout.class), preservePitchSize, true, true));
			Dimension defaults = layout.defaultContentSize();
			Dimension viewport = new Dimension(defaults.width * 3 / 4, defaults.height);
			layout.resize(viewport);
			double originalViewportScale = layout.viewportScale();
			double originalGuiScale = layout.runtimeGuiScale();
			double originalHeight = layout.allocatedBounds().height;
			double requestedHeight = layout.bounds(FIELD).height + 30;

			resizeForPitchHeight(layout, requestedHeight, viewport.width + 300);

			assertEquals(originalViewportScale, layout.viewportScale(), SCALE_TOLERANCE);
			assertEquals(originalGuiScale, layout.runtimeGuiScale(), SCALE_TOLERANCE);
			assertEquals(originalHeight, layout.allocatedBounds().height, PIXEL_TOLERANCE);
			assertEquals(requestedHeight, layout.bounds(FIELD).height, PIXEL_TOLERANCE);
			assertWithinViewport(layout);
		}
	}

	@Test
	void landscapeDividerDragRespectsMaximumViewportWidth() {
		ClientLayoutManager layout = defaultLayout(ClientLayout.LANDSCAPE);
		double originalViewportScale = layout.viewportScale();
		double originalHeight = layout.allocatedBounds().height;
		double pitchHeight = layout.bounds(FIELD).height;
		int maximumWidth = layout.viewportSize().width + 25;

		resizeForPitchHeight(layout, pitchHeight + 100, maximumWidth);

		assertEquals(maximumWidth, layout.viewportSize().width);
		assertEquals(originalViewportScale, layout.viewportScale(), SCALE_TOLERANCE);
		assertEquals(originalHeight, layout.allocatedBounds().height, PIXEL_TOLERANCE);
		assertTrue(layout.bounds(FIELD).height > pitchHeight);
		assertTrue(layout.bounds(FIELD).height < pitchHeight + 100);
		assertWithinViewport(layout);
	}

	@Test
	void portraitSupportsBothResizePolicies() {
		ClientLayoutManager flexible = layout(ClientLayout.PORTRAIT, 0.75);
		ClientLayoutManager proportional = ClientLayoutManager.forSettings(new LayoutSettings(ClientLayout.PORTRAIT, 0.75,
				new EnumMap<>(ClientLayout.class), true, false, true));
		Dimension viewport = new Dimension(1000, 1400);
		flexible.resize(viewport);
		proportional.resize(viewport);

		assertEquals(new Rectangle(viewport), pixelBounds(flexible.allocatedBounds()));
		assertTrue(proportional.allocatedBounds().height < viewport.height);
		assertEquals(proportional.runtimeGuiScale(), flexible.runtimeGuiScale(), SCALE_TOLERANCE);
		assertEquals(proportional.pitchScale(), flexible.pitchScale(), SCALE_TOLERANCE);
		assertTrue(bounds(flexible, LOG).height > bounds(proportional, LOG).height);
		assertWithinViewport(flexible);
		assertWithinViewport(proportional);
	}

	@Test
	void squareSupportsBothResizePolicies() {
		ClientLayoutManager flexible = layout(ClientLayout.SQUARE, 1.0);
		ClientLayoutManager proportional = ClientLayoutManager.forSettings(new LayoutSettings(ClientLayout.SQUARE, 1.0,
				new EnumMap<>(ClientLayout.class), true, true, false));
		Dimension defaults = proportional.defaultContentSize();
		Dimension viewport = new Dimension(defaults.width + 500, defaults.height);
		flexible.resize(viewport);
		proportional.resize(viewport);

		assertEquals(new Rectangle(viewport), pixelBounds(flexible.allocatedBounds()));
		assertTrue(proportional.allocatedBounds().width < viewport.width);
		assertEquals(proportional.runtimeGuiScale(), flexible.runtimeGuiScale(), SCALE_TOLERANCE);
		assertEquals(proportional.pitchScale(), flexible.pitchScale(), SCALE_TOLERANCE);
		assertTrue(bounds(flexible, SCORE).width > bounds(proportional, SCORE).width);
		assertWithinViewport(flexible);
		assertWithinViewport(proportional);
	}

	private ClientLayoutManager layout(ClientLayout orientation, double guiScale) {
		return ClientLayoutManager.forSettings(new LayoutSettings(orientation, guiScale,
				new EnumMap<>(ClientLayout.class), true, true, true));
	}

	private ClientLayoutManager defaultLayout(ClientLayout orientation) {
		ClientLayoutManager layout = layout(orientation, 1.0);
		layout.resize(layout.defaultContentSize());
		return layout;
	}

	private void resizeForPitchHeight(ClientLayoutManager layout, double requestedHeight, int widthLimit) {
		Dimension viewport = layout.viewportSize();
		double minimumHeight = layout.nominalPitchHeight() / 2;
		double width = layout.widthForPitchHeight(requestedHeight, minimumHeight, widthLimit);
		assertTrue(width > 0);
		layout.rememberContentWidth(width);
		layout.resize(new Dimension((int) Math.ceil(width), viewport.height));
	}

	private Rectangle bounds(ClientLayoutManager layout, Area area) {
		return pixelBounds(layout.bounds(area));
	}

	private void assertWithinViewport(ClientLayoutManager layout) {
		Rectangle viewport = new Rectangle(layout.viewportSize());
		for (Area area : Area.values()) {
			assertTrue(viewport.contains(bounds(layout, area)), area.name());
		}
	}

	private void assertGameArea(ClientLayoutManager layout) {
		assertWithinViewport(layout);
		Rectangle home = bounds(layout, HOME_SIDEBAR);
		Rectangle field = bounds(layout, FIELD);
		Rectangle away = bounds(layout, AWAY_SIDEBAR);
		assertEquals(home.getMaxX(), field.getMinX(), PIXEL_TOLERANCE);
		assertEquals(field.getMaxX(), away.getMinX(), PIXEL_TOLERANCE);
		assertTrue(home.contains(pixelBounds(layout.homeReserveBoxBounds())));
	}

	private void assertBottomInfoArea(ClientLayoutManager layout, Rectangle gameArea) {
		Rectangle score = bounds(layout, SCORE);
		Rectangle log = bounds(layout, LOG);
		Rectangle chat = bounds(layout, CHAT);
		assertEquals(gameArea.getMaxY(), score.getMinY(), PIXEL_TOLERANCE);
		assertEquals(gameArea.x, score.x);
		assertEquals(gameArea.width, score.width, PIXEL_TOLERANCE);
		assertEquals(score.getMaxY(), log.getMinY(), PIXEL_TOLERANCE);
		assertEquals(log.y, chat.y);
		assertEquals(log.height, chat.height);
		assertEquals(log.getMaxX(), chat.getMinX(), PIXEL_TOLERANCE);
		assertEquals(score.x, log.x);
		assertEquals(score.getMaxX(), chat.getMaxX(), PIXEL_TOLERANCE);
	}
}
