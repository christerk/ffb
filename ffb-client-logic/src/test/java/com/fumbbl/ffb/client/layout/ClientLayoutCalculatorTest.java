package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.CoordinateConverter;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.ReserveBoxViewport;
import com.fumbbl.ffb.client.SetupDragHitTester;
import com.fumbbl.ffb.client.UiDimensionProvider;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientLayoutCalculatorTest {

	@Test
	void measuresLandscapeFromTheGameAreaAndBottomInfoArea() {
		assertEquals(new Dimension(1072, 712), naturalSize(ClientLayout.LANDSCAPE));
	}

	@Test
	void measuresPortraitFromTheGameAreaAndBottomInfoArea() {
		assertEquals(new Dimension(782, 969), naturalSize(ClientLayout.PORTRAIT));
	}

	@Test
	void measuresSquareFromTheGameAreaAndSideInfoArea() {
		assertEquals(new Dimension(1044, 782), naturalSize(ClientLayout.SQUARE));
	}

	@Test
	void measuresWideFromTheGameAreaAndBottomInfoArea() {
		assertEquals(new Dimension(1776, 1030), naturalSize(ClientLayout.WIDE));
	}

	@Test
	void arrangesLandscapeAsGameAreaAboveBottomInfoArea() {
		ClientLayoutResult result = layout(ClientLayout.LANDSCAPE);

		assertEquals(new Rectangle(0, 0, 145, 712), result.homeSidebarBounds());
		assertEquals(new Rectangle(145, 0, 782, 452), result.fieldBounds());
		assertEquals(new Rectangle(145, 452, 782, 32), result.scoreBarBounds());
		assertEquals(new Rectangle(146, 485, 389, 226), result.logBounds());
		assertEquals(new Rectangle(537, 485, 389, 226), result.chatBounds());
		assertEquals(new Rectangle(927, 0, 145, 712), result.awaySidebarBounds());
		assertEquals(new Rectangle(0, 0, 145, 430), result.homeReserveBoxBounds());
		assertEquals(1.0, result.pitchScale(), 0.0001);
	}

	@Test
	void arrangesPortraitAsGameAreaAboveBottomInfoArea() {
		ClientLayoutResult result = layout(ClientLayout.PORTRAIT);

		assertEquals(new Rectangle(0, 0, 165, 782), result.homeSidebarBounds());
		assertEquals(new Rectangle(165, 0, 452, 782), result.fieldBounds());
		assertEquals(new Rectangle(617, 0, 165, 782), result.awaySidebarBounds());
		assertEquals(new Rectangle(0, 782, 782, 32), result.scoreBarBounds());
		assertEquals(new Rectangle(1, 815, 389, 153), result.logBounds());
		assertEquals(new Rectangle(392, 815, 389, 153), result.chatBounds());
		assertEquals(new Rectangle(0, 0, 165, 472), result.homeReserveBoxBounds());
		assertEquals(1.0, result.pitchScale(), 0.0001);
	}

	@Test
	void arrangesSquareAsGameAreaBesideSideInfoArea() {
		ClientLayoutResult result = layout(ClientLayout.SQUARE);

		assertEquals(new Rectangle(0, 0, 165, 782), result.homeSidebarBounds());
		assertEquals(new Rectangle(165, 0, 452, 782), result.fieldBounds());
		assertEquals(new Rectangle(617, 0, 165, 782), result.awaySidebarBounds());
		assertEquals(new Rectangle(783, 343, 260, 96), result.scoreBarBounds());
		assertEquals(new Rectangle(783, 1, 260, 342), result.logBounds());
		assertEquals(new Rectangle(783, 439, 260, 342), result.chatBounds());
		assertEquals(new Rectangle(0, 0, 165, 472), result.homeReserveBoxBounds());
		assertEquals(1.0, result.pitchScale(), 0.0001);
	}

	@Test
	void arrangesWideAsGameAreaAboveBottomInfoArea() {
		ClientLayoutResult result = layout(ClientLayout.WIDE);

		assertEquals(new Rectangle(1, 0, 145, 1030), result.homeSidebarBounds());
		assertEquals(new Rectangle(146, 0, 1484, 857), result.fieldBounds());
		assertEquals(new Rectangle(1630, 0, 145, 1030), result.awaySidebarBounds());
		assertEquals(new Rectangle(146, 857, 1484, 32), result.scoreBarBounds());
		assertEquals(new Rectangle(147, 890, 740, 139), result.logBounds());
		assertEquals(new Rectangle(889, 890, 740, 139), result.chatBounds());
		assertEquals(new Rectangle(1, 0, 145, 430), result.homeReserveBoxBounds());
		assertEquals(1.0, result.pitchScale(), 0.0001);
		assertEquals(1.0, result.runtimeGuiScale(), 0.0001);
		assertEquals(1.0, result.runtimeDugoutScale(), 0.0001);
	}

	@Test
	void narrowSquareViewportFitsTheSidebarSectionsWithinThePitchHeight() {
		ClientLayout layout = ClientLayout.SQUARE;
		LayoutSettings settings = new LayoutSettings(layout, 1.0);
		Dimension viewport = new Dimension(786, 900);
		ClientLayoutResult result = new ClientLayoutCalculator().calculate(settings, viewport);
		double guiScale = result.runtimeGuiScale();
		int sidebarContentsHeight = 0;
		for (Component section : new Component[] { Component.BOX, Component.BUTTON_BOX,
				Component.TURN_DICE_STATUS, Component.RESOURCE }) {
			sidebarContentsHeight += (int) (section.dimension(layout).height * guiScale);
		}

		assertTrue(result.homeSidebarBounds().height >= sidebarContentsHeight);
		assertTrue(result.awaySidebarBounds().height >= sidebarContentsHeight);
		assertValidLayout(layout, viewport, result);
	}

	@Test
	void returnsDefensiveCopies() {
		ClientLayoutResult result = layout(ClientLayout.LANDSCAPE);

		Dimension contentSize = result.contentSize();
		contentSize.width = 1;
		Rectangle fieldBounds = result.fieldBounds();
		fieldBounds.x = 1;
		Rectangle homeReserveBoxBounds = result.homeReserveBoxBounds();
		homeReserveBoxBounds.x = 1;

		assertEquals(new Dimension(1072, 712), result.contentSize());
		assertEquals(new Rectangle(145, 0, 782, 452), result.fieldBounds());
		assertEquals(new Rectangle(0, 0, 145, 430), result.homeReserveBoxBounds());
		assertEquals(1.0, result.pitchScale(), 0.0001);
	}

	@Test
	void enlargingTheViewportGrowsBothGuiAndPitchAcrossAllLayouts() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		for (ClientLayout layout : ClientLayout.values()) {
			LayoutSettings settings = new LayoutSettings(layout, 0.75);
			Dimension defaults = calculator.defaultContentSize(settings);
			ClientLayoutResult initial = calculator.calculate(settings, defaults);
			for (Dimension size : new Dimension[] {
					new Dimension(defaults.width + 320, defaults.height),
					new Dimension(defaults.width, defaults.height + 270)
			}) {
				ClientLayoutResult resized = calculator.calculate(settings, size);
				assertValidLayout(layout, size, resized);
				assertEquals(initial.homeReserveBoxBounds().getSize(), resized.homeReserveBoxBounds().getSize());
				assertEquals(initial.scoreBarBounds().height, resized.scoreBarBounds().height);
				if (layout == ClientLayout.LANDSCAPE || layout == ClientLayout.WIDE) {
					assertEquals(initial.chatBounds().height, resized.chatBounds().height);
				}
				assertEquals(0.75, resized.runtimeGuiScale());
				assertTrue(resized.pitchScale() >= initial.pitchScale());
			}
			Dimension larger = new Dimension(2 * defaults.width, 2 * defaults.height);
			ClientLayoutResult enlarged = calculator.calculate(settings, larger);
			assertValidLayout(layout, larger, enlarged);
			assertEquals(1.5, enlarged.runtimeGuiScale());
			assertTrue(enlarged.homeReserveBoxBounds().width > initial.homeReserveBoxBounds().width);
			assertTrue(enlarged.scoreBarBounds().height > initial.scoreBarBounds().height);
			assertTrue(enlarged.pitchScale() > initial.pitchScale(), layout.toString());
			assertEquals(0.75, settings.getGuiScale());

			Dimension wider = new Dimension(larger.width + 350, larger.height);
			ClientLayoutResult wideResult = calculator.calculate(settings, wider);
			assertValidLayout(layout, wider, wideResult);
			assertEquals(enlarged.runtimeGuiScale(), wideResult.runtimeGuiScale());
			assertTrue(wideResult.pitchScale() >= enlarged.pitchScale());
		}
	}

	@Test
	void guiScaleChangesUsingTheSameViewport() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		for (ClientLayout layout : ClientLayout.values()) {
			LayoutSettings settings = new LayoutSettings(layout, 1.0);
			Dimension size = calculator.defaultContentSize(settings);
			ClientLayoutResult largeGui = calculator.calculate(settings, size);
			settings.setGuiScale(0.5);
			ClientLayoutResult smallGui = calculator.calculate(settings, size);
			assertValidLayout(layout, size, smallGui);
			assertTrue(smallGui.homeSidebarBounds().width < largeGui.homeSidebarBounds().width);
			assertTrue(smallGui.pitchScale() >= largeGui.pitchScale(), layout.toString());
			assertEquals(size, calculator.defaultContentSize(settings));
		}
	}

	@Test
	void pitchFitsSmallViewportsWithoutAFloorOrASeparateGuiCap() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		for (ClientLayout layout : ClientLayout.values()) {
			LayoutSettings settings = new LayoutSettings(layout, 1.0);
			Dimension defaults = calculator.defaultContentSize(settings);
			Dimension small = new Dimension(defaults.width / 3, defaults.height / 3);
			ClientLayoutResult result = calculator.calculate(settings, small);
			assertValidLayout(layout, small, result);
			assertEquals(Math.min((double) small.width / defaults.width, (double) small.height / defaults.height),
					result.runtimeGuiScale());
			assertTrue(result.pitchScale() < 0.5, layout.toString());
			assertEquals(1.0, settings.getGuiScale());
		}
	}

	@Test
	void landscapeAndWideCenterTheRailsWithThePitchWhenTheBottomPanelsFitBetweenThem() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		for (ClientLayout layout : new ClientLayout[] { ClientLayout.LANDSCAPE, ClientLayout.WIDE }) {
			LayoutSettings settings = new LayoutSettings(layout, 0.75);
			Dimension defaults = calculator.defaultContentSize(settings);
			Dimension initialSize = new Dimension(defaults.width + 500, defaults.height);
			Dimension size = new Dimension(initialSize.width + 500, initialSize.height);
			ClientLayoutResult initial = calculator.calculate(settings, initialSize);
			ClientLayoutResult result = calculator.calculate(settings, size);
			assertValidLayout(layout, size, result);
			Rectangle home = result.homeSidebarBounds();
			Rectangle away = result.awaySidebarBounds();
			Rectangle pitch = result.fieldBounds();
			assertEquals(pitch.x, home.x + home.width);
			assertEquals(pitch.x + pitch.width, away.x);
			assertEquals(initial.homeSidebarBounds().x + 250, home.x);
			assertEquals(home.x, size.width - away.x - away.width, 1);
			assertEquals(home.x, result.homeReserveBoxBounds().x);
			assertCenteredAfterWidening(initial.scoreBarBounds(), result.scoreBarBounds());
			assertCenteredAfterWidening(initial.logBounds(), result.logBounds());
			assertCenteredAfterWidening(initial.chatBounds(), result.chatBounds());
		}
	}

	private void assertCenteredAfterWidening(Rectangle initial, Rectangle widened) {
		Rectangle shifted = new Rectangle(initial);
		shifted.translate(250, 0);
		assertEquals(shifted, widened);
	}

	@Test
	void portraitAndSquareKeepTheRailsAgainstThePitchWhenTheViewportIsWide() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		for (ClientLayout layout : new ClientLayout[] { ClientLayout.PORTRAIT, ClientLayout.SQUARE }) {
			LayoutSettings settings = new LayoutSettings(layout, 0.8);
			settings.setFlexibleSquareResize(false);
			Dimension defaults = calculator.defaultContentSize(settings);
			Dimension size = new Dimension(defaults.width + 500, defaults.height);
			ClientLayoutResult result = calculator.calculate(settings, size);
			assertValidLayout(layout, size, result);
			assertTrue(result.homeSidebarBounds().x > 0);
			if (layout == ClientLayout.PORTRAIT) {
				assertEquals(result.scoreBarBounds().y, result.homeSidebarBounds().height);
				assertEquals(result.scoreBarBounds().y, result.awaySidebarBounds().height);
			}
		}
	}

	@Test
	void inputAndSetupDragFollowRenderedPitchThroughGuiAndViewportChanges() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		for (ClientLayout layout : ClientLayout.values()) {
			LayoutSettings settings = new LayoutSettings(layout, 1.0);
			UiDimensionProvider dimensions = new UiDimensionProvider(settings);
			PitchViewport viewport = new PitchViewport(settings);
			ReserveBoxViewport reserves = new ReserveBoxViewport(dimensions);
			CoordinateConverter input = new CoordinateConverter(viewport);
			SetupDragHitTester setup = new SetupDragHitTester(viewport, reserves);
			JPanel field = new JPanel();
			ClientLayoutPanel panel = new ClientLayoutPanel(field, new JPanel(), new JPanel(),
					new JPanel(), new JPanel(), new JPanel(), new JPanel());
			Dimension defaults = calculator.defaultContentSize(settings);
			for (Dimension size : new Dimension[] { defaults, new Dimension(defaults.width + 253, defaults.height + 166) }) {
				for (double guiScale : new double[] { 1.0, 0.65 }) {
					settings.setGuiScale(guiScale);
					ClientLayoutResult result = calculator.calculate(settings, size);
					dimensions.setRuntimeGuiScale(result.runtimeGuiScale());
					reserves.setViewportBounds(result.homeReserveBoxBounds());
					viewport.setRuntimePitchScale(result.pitchScale());
					viewport.setViewportBounds(result.fieldBounds());
					panel.apply(result);

					assertEquals(size, panel.getSize());
					assertEquals(result.fieldBounds(), field.getBounds());
					FieldCoordinate coordinate = new FieldCoordinate(23, 11);
					Point screen = viewport.worldToScreen(coordinate, true);
					MouseEvent click = new MouseEvent(field, MouseEvent.MOUSE_PRESSED, 0, 0,
							screen.x - field.getX(), screen.y - field.getY(), 1, false);
					assertEquals(coordinate, input.getFieldCoordinate(click));
					assertEquals(coordinate, setup.toFieldCoordinate(screen, 0));
					assertNull(setup.toFieldCoordinate(new Point(field.getX() + field.getWidth(), screen.y), 0));
					Rectangle reserve = result.homeReserveBoxBounds();
					assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0),
							setup.toFieldCoordinate(new Point(reserve.x + 1, reserve.y + 1), 0));
				}
			}
		}
	}

	private void assertValidLayout(ClientLayout layout, Dimension size, ClientLayoutResult result) {
		assertEquals(size, result.contentSize());
		Rectangle viewport = new Rectangle(size);
		Rectangle field = result.fieldBounds();
		Dimension base = Component.FIELD.dimension(layout);
		assertEquals(base.width * result.pitchScale(), field.width, 1.0);
		assertEquals(base.height * result.pitchScale(), field.height, 1.0);
		assertTrue(viewport.contains(field), layout.toString());

		Rectangle home = result.homeSidebarBounds();
		Rectangle away = result.awaySidebarBounds();
		assertTrue(viewport.contains(home));
		assertTrue(home.contains(result.homeReserveBoxBounds()));
		assertTrue(viewport.contains(away));
		assertEquals(home.x + home.width, field.x);
		assertEquals(field.x + field.width, away.x);
		if (!layout.isPortrait()) {
			Rectangle score = result.scoreBarBounds();
			Rectangle log = result.logBounds();
			Rectangle chat = result.chatBounds();
			assertEquals(field.x, score.x);
			assertEquals(field.width, score.width);
			assertEquals(field.y + field.height, score.y);
			assertEquals(score.x + 1, log.x);
			assertEquals(score.y + score.height + 1, log.y);
			assertEquals(log.y, chat.y);
			assertEquals(log.x + log.width + 2, chat.x);
			assertEquals(away.x - 1, chat.x + chat.width);
		}

		for (Rectangle panel : new Rectangle[] { result.scoreBarBounds(), result.logBounds(), result.chatBounds() }) {
			assertTrue(viewport.contains(panel), layout + " " + panel);
			assertTrue(!panel.intersects(field) && !panel.intersects(home) && !panel.intersects(away),
					layout + " " + panel);
		}
		if (layout == ClientLayout.SQUARE) {
			Rectangle score = result.scoreBarBounds();
			Rectangle log = result.logBounds();
			Rectangle chat = result.chatBounds();

			assertEquals(field.height, home.height);
			assertEquals(field.height, away.height);

			assertEquals(away.x + away.width + 1, log.x);
			assertEquals(log.x, score.x);
			assertEquals(log.x, chat.x);

			assertEquals(log.width, score.width);
			assertEquals(log.width, chat.width);

			assertEquals(1, log.y);
			assertEquals(log.y + log.height, score.y);
			assertEquals(score.y + score.height, chat.y);
			assertEquals(field.height - 1, chat.y + chat.height);

			assertEquals(log.height, chat.height, 1);

			assertEquals(result.layoutBounds().x, home.x);

			assertEquals(result.layoutBounds().x + result.layoutBounds().width - 1,
					score.x + score.width);
		}

		if (layout == ClientLayout.PORTRAIT) {
			Rectangle score = result.scoreBarBounds();
			Rectangle log = result.logBounds();
			Rectangle chat = result.chatBounds();

			assertEquals(field.height, home.height);
			assertEquals(field.height, away.height);

			assertEquals(home.x, score.x);
			assertEquals(home.width + field.width + away.width, score.width);
			assertEquals(field.height, score.y);

			assertEquals(score.x + 1, log.x);
			assertEquals(score.y + score.height + 1, log.y);
			assertEquals(log.y, chat.y);
			assertEquals(log.height, chat.height);
			assertEquals(log.x + log.width + 2, chat.x);
			assertEquals(away.x + away.width - 1, chat.x + chat.width);

			assertEquals(result.layoutBounds().height - 1, log.y + log.height);
			assertEquals(result.layoutBounds().height - 1, chat.y + chat.height);
		}
	}

	private Dimension naturalSize(ClientLayout layout) {
		return new ClientLayoutCalculator().defaultContentSize(new LayoutSettings(layout, 1.0));
	}

	private ClientLayoutResult layout(ClientLayout layout) {
		return new ClientLayoutCalculator().calculate(new LayoutSettings(layout, 1.0), naturalSize(layout));
	}

	@Test
	void landscapeSupportsBothManualPitchFittingPolicies() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0);

		settings.setDividerScale(1.1);

		Dimension viewport = calculator.defaultContentSize(settings);

		ClientLayoutResult original = calculator.calculate(settings, viewport);

		settings.setGuiScale(0.75);
		settings.setPreservePitchSize(true);

		ClientLayoutResult preserved = calculator.calculate(settings, viewport);

		assertEquals(original.layoutBounds(), preserved.layoutBounds());
		assertEquals(original.fieldBounds(), preserved.fieldBounds());
		assertTrue(preserved.logBounds().height > original.logBounds().height);
		assertTrue(preserved.homeSidebarBounds().width < original.homeSidebarBounds().width);

		settings.setPreservePitchSize(false);

		ClientLayoutResult expanded = calculator.calculate(settings, viewport);

		assertEquals(original.layoutBounds(), expanded.layoutBounds());
		assertTrue(expanded.fieldBounds().height > preserved.fieldBounds().height);
		assertTrue(expanded.logBounds().height < preserved.logBounds().height);

		settings.setGuiScale(1.0);

		ClientLayoutResult restored = calculator.calculate(settings, viewport);

		assertEquals(original.fieldBounds(), restored.fieldBounds());
		assertEquals(original.layoutBounds(), restored.layoutBounds());
	}

	@Test
	void landscapeDividerDragPreservesViewportScale() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();

		for (boolean preservePitchSize : new boolean[] { true, false }) {
			LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, 0.75);

			settings.setPreservePitchSize(preservePitchSize);

			Dimension reference = calculator.defaultContentSize(settings);

			Dimension viewport = new Dimension(
					reference.width * 3 / 4,
					reference.height);

			ClientLayoutResult original = calculator.calculate(settings, viewport);

			int delta = 30;

			ClientLayoutCalculator.DividerAdjustment adjustment = calculator.dividerAdjustment(
					settings, original,
					original.fieldBounds().height + delta,
					viewport.width + 300);

			assertNotNull(adjustment);

			settings.setDividerScale(adjustment.dividerScale());

			Dimension resizedViewport = new Dimension(
					adjustment.viewportWidth(), viewport.height);

			ClientLayoutResult adjusted = calculator.calculate(
					settings, resizedViewport);

			assertEquals(original.viewportScale(),
					adjusted.viewportScale(), 0.001);

			assertEquals(original.runtimeGuiScale(),
					adjusted.runtimeGuiScale(), 0.001);

			assertEquals(original.layoutBounds().height,
					adjusted.layoutBounds().height, 1.0);

			assertEquals(original.fieldBounds().height + delta,
					adjusted.fieldBounds().height, 1.0);

			assertValidLayout(
					ClientLayout.LANDSCAPE, resizedViewport, adjusted);
		}
	}

	@Test
	void landscapeDividerDragRespectsMaximumViewportWidth() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		LayoutSettings settings = new LayoutSettings(ClientLayout.LANDSCAPE, 1.0);

		Dimension viewport = calculator.defaultContentSize(settings);
		ClientLayoutResult original = calculator.calculate(settings, viewport);

		int maximumWidth = viewport.width + 25;

		ClientLayoutCalculator.DividerAdjustment adjustment = calculator.dividerAdjustment(
				settings, original,
				original.fieldBounds().height + 100,
				maximumWidth);

		assertNotNull(adjustment);
		assertEquals(maximumWidth, adjustment.viewportWidth());

		settings.setDividerScale(adjustment.dividerScale());

		Dimension resizedViewport = new Dimension(
				adjustment.viewportWidth(), viewport.height);

		ClientLayoutResult adjusted = calculator.calculate(
				settings, resizedViewport);

		assertEquals(original.viewportScale(),
				adjusted.viewportScale(), 0.001);

		assertEquals(original.layoutBounds().height,
				adjusted.layoutBounds().height, 1.0);

		assertTrue(adjusted.fieldBounds().height > original.fieldBounds().height);
		assertTrue(adjusted.fieldBounds().height < original.fieldBounds().height + 100);

		assertValidLayout(
				ClientLayout.LANDSCAPE, resizedViewport, adjusted);
	}

	@Test
	void portraitSupportsBothResizePolicies() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		LayoutSettings settings = new LayoutSettings(ClientLayout.PORTRAIT, 0.75);

		Dimension viewport = new Dimension(1000, 1400);

		settings.setFlexiblePortraitResize(true);
		ClientLayoutResult flexible = calculator.calculate(settings, viewport);

		settings.setFlexiblePortraitResize(false);
		ClientLayoutResult proportional = calculator.calculate(settings, viewport);

		assertEquals(new Rectangle(viewport), flexible.layoutBounds());
		assertEquals(flexible.viewportScale(), proportional.viewportScale());
		assertEquals(flexible.runtimeGuiScale(), proportional.runtimeGuiScale());

		assertTrue(proportional.layoutBounds().height < viewport.height);

		assertValidLayout(ClientLayout.PORTRAIT, viewport, flexible);
		assertValidLayout(ClientLayout.PORTRAIT, viewport, proportional);
	}

	@Test
	void squareSupportsBothResizePolicies() {
		ClientLayoutCalculator calculator = new ClientLayoutCalculator();
		LayoutSettings settings = new LayoutSettings(ClientLayout.SQUARE, 1.0);

		Dimension reference = calculator.defaultContentSize(settings);
		Dimension viewport = new Dimension(reference.width + 500, reference.height);

		settings.setFlexibleSquareResize(false);
		ClientLayoutResult proportional = calculator.calculate(settings, viewport);

		settings.setFlexibleSquareResize(true);
		ClientLayoutResult flexible = calculator.calculate(settings, viewport);

		assertEquals(new Rectangle(viewport), flexible.layoutBounds());

		assertEquals(proportional.viewportScale(), flexible.viewportScale());
		assertEquals(proportional.runtimeGuiScale(), flexible.runtimeGuiScale());
		assertEquals(proportional.pitchScale(), flexible.pitchScale());

		assertEquals(proportional.fieldBounds().getSize(), flexible.fieldBounds().getSize());
		assertEquals(proportional.scoreBarBounds().width + 500, flexible.scoreBarBounds().width);

		assertValidLayout(ClientLayout.SQUARE, viewport, proportional);
		assertValidLayout(ClientLayout.SQUARE, viewport, flexible);
	}
}
