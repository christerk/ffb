package com.fumbbl.ffb.client;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.layout.ClientLayoutManager;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.OptionalInt;
import java.util.function.Supplier;

import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.FIELD;

final class LogDividerComponent extends JPanel {
	private static final int HANDLE_WIDTH = 40;
	private static final int HANDLE_HEIGHT = 5;
	private static final double MINIMUM_PITCH_FRACTION = 0.5;

	private final FantasyFootballClient client;
	private final JFrame window;
	private final JDesktopPane desktop;
	private final Component pitch;
	private final WindowSizing windowSizing;
	private final Supplier<ClientLayoutManager> currentLayout;
	private final Runnable applyClientLayout;

	LogDividerComponent(FantasyFootballClient client, JFrame window, JDesktopPane desktop, Component pitch,
			WindowSizing windowSizing, Supplier<ClientLayoutManager> currentLayout, Runnable applyClientLayout) {
		this.client = client;
		this.window = window;
		this.desktop = desktop;
		this.pitch = pitch;
		this.windowSizing = windowSizing;
		this.currentLayout = currentLayout;
		this.applyClientLayout = applyClientLayout;

		setBackground(Color.GRAY);
		setCursor(Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR));

		MouseAdapter drag = new MouseAdapter() {
			private int grabOffset;

			@Override
			public void mousePressed(MouseEvent event) {
				grabOffset = event.getY() - getHeight() / 2;
			}

			@Override
			public void mouseDragged(MouseEvent event) {
				if (isShowing()) {
					int requestedHeight = event.getYOnScreen() - grabOffset - pitch.getLocationOnScreen().y;
					requestPitchHeight(requestedHeight);
				}
			}

			@Override
			public void mouseReleased(MouseEvent event) {
				persistOffset();
			}
		};
		addMouseListener(drag);
		addMouseMotionListener(drag);
	}

	Rectangle2D.Double boundsFor(ClientLayoutManager layout) {
		if (!supports(layout)) {
			return new Rectangle2D.Double();
		}

		Rectangle2D.Double field = layout.bounds(FIELD);
		return new Rectangle2D.Double(
				field.getCenterX() - HANDLE_WIDTH / 2.0,
				field.getMaxY() - HANDLE_HEIGHT / 2.0,
				HANDLE_WIDTH, HANDLE_HEIGHT);
	}

	private void requestPitchHeight(int requestedHeight) {
		ClientLayoutManager layout = currentLayout.get();
		if (!supports(layout)) {
			return;
		}

		OptionalInt widthLimit = windowSizing.contentWidthLimit(window, desktop);
		if (!widthLimit.isPresent()) {
			return;
		}

		layout.resize(desktop.getSize());

		double minimumHeight = layout.nominalPitchHeight() * MINIMUM_PITCH_FRACTION;
		double fittedWidth = layout.widthForPitchHeight(requestedHeight, minimumHeight, widthLimit.getAsInt());
		if (fittedWidth <= 0) {
			return;
		}

		layout.rememberContentWidth(fittedWidth);
		windowSizing.applyContentWidth(window, desktop, (int) Math.ceil(fittedWidth), layout.minimumContentSize());
		applyClientLayout.run();
	}

	private boolean supports(ClientLayoutManager layout) {
		return layout.getDividerOffsetProperty() != null;
	}

	void restoreOffset() {
		ClientLayoutManager layout = currentLayout.get();
		CommonProperty property = layout.getDividerOffsetProperty();

		if (property != null) {
			layout.setDividerOffset(Double.parseDouble(client.getProperty(property)));
		}
	}

	private void persistOffset() {
		ClientLayoutManager layout = currentLayout.get();
		CommonProperty property = layout.getDividerOffsetProperty();

		if (property != null) {
			double offset = layout.getDividerOffset();

			if (offset != Double.parseDouble(client.getProperty(property))) {
				client.setProperty(property, Double.toString(offset));
				client.saveUserSettings(false);
			}
		}
	}
}
