package com.fumbbl.ffb.client.util;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.ReserveBoxViewport;
import com.fumbbl.ffb.client.SetupDragHitTester;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.layout.ClientLayoutManager;
import com.fumbbl.ffb.client.ui.BoxComponent;
import com.fumbbl.ffb.client.ui.SideBarComponent;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.EnumMap;

import static com.fumbbl.ffb.client.layout.ClientLayoutPanel.pixelBounds;
import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.FIELD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class UtilClientPlayerDragTest {

	private final JPanel field = new JPanel();
	private final JPanel box = new JPanel();
	private final PitchViewport pitch = new PitchViewport(ClientLayout.LANDSCAPE);
	private final FantasyFootballClient client = mock(FantasyFootballClient.class);

	UtilClientPlayerDragTest() {
		ClientLayout orientation = ClientLayout.LANDSCAPE;
		LayoutSettings settings = new LayoutSettings(orientation, 0.75,
				new EnumMap<>(ClientLayout.class), true, false, false);
		ClientLayoutManager layout = ClientLayoutManager.forSettings(settings);
		Dimension defaults = layout.defaultContentSize();
		layout.resize(new Dimension(defaults.width + 100, defaults.height));

		JPanel content = new JPanel(null);
		content.add(field);
		content.add(box);
		field.setBounds(pixelBounds(layout.bounds(FIELD)));
		box.setBounds(pixelBounds(layout.homeReserveBoxBounds()));

		pitch.configure(orientation, layout.pitchScale(), field.getBounds());
		ReserveBoxViewport reserves = new ReserveBoxViewport(
				new UiDimensionProvider(orientation, layout.runtimeGuiScale()));
		reserves.setViewportBounds(box.getBounds());

		UserInterface window = mock(UserInterface.class);
		SideBarComponent sidebar = mock(SideBarComponent.class);
		BoxComponent boxComponent = mock(BoxComponent.class);
		given(client.getUserInterface()).willReturn(window);
		given(window.getSetupDragHitTester()).willReturn(new SetupDragHitTester(pitch, reserves));
		given(window.getSideBarHome()).willReturn(sidebar);
		given(sidebar.getBoxComponent()).willReturn(boxComponent);
		given(window.toClientContentPoint(any(Component.class), any(Point.class)))
				.willAnswer(call -> SwingUtilities.convertPoint(call.getArgument(0), call.getArgument(1), content));
	}

	@Test
	void boxModeCrossesFromBoxToFieldAfterBoxWidth() {
		FieldCoordinate coordinate = new FieldCoordinate(0, 0);
		Point destination = pitch.worldToScreen(coordinate, true);
		assertEquals(coordinate, getFieldCoordinate(box, destination.x - box.getX(), destination.y - box.getY()));
	}

	@Test
	void fieldModeCrossesFromFieldToBoxForNegativeX() {
		int left = box.getX() - field.getX();
		int right = left + box.getWidth() - 1;
		int top = box.getY() - field.getY();

		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 2), getFieldCoordinate(field, right, top));
		assertEquals(new FieldCoordinate(FieldCoordinate.RSV_HOME_X, 0), getFieldCoordinate(field, left, top));
		assertNull(getFieldCoordinate(field, left - 1, top));
	}

	private FieldCoordinate getFieldCoordinate(Component source, int x, int y) {
		MouseEvent event = new MouseEvent(source, MouseEvent.MOUSE_DRAGGED, 0, 0, x, y, 0, false);
		return UtilClientPlayerDrag.getFieldCoordinate(client, event);
	}
}
