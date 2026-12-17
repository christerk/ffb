package com.fumbbl.ffb.client.layout;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

final class LogDividerComponent extends JPanel {

	private static final int HANDLE_WIDTH = 40;
	private static final int HANDLE_HEIGHT = 5;

	LogDividerComponent(LandscapeLayout layout) {
		setBackground(Color.GRAY);
		setCursor(Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR));

		MouseAdapter drag = new MouseAdapter() {
			private int grabOffset;

			@Override
			public void mousePressed(MouseEvent event) {
				grabOffset = event.getY() - HANDLE_HEIGHT / 2;
			}

			@Override
			public void mouseDragged(MouseEvent event) {
				int pitchY = layout.field.getLocationOnScreen().y;
				int requestedHeight = event.getYOnScreen() - pitchY - grabOffset;

				layout.dividerDragged(requestedHeight);
			}

			@Override
			public void mouseReleased(MouseEvent event) {
				layout.savePitchFactor();
			}
		};

		addMouseListener(drag);
		addMouseMotionListener(drag);
	}

	void positionAt(Rectangle pitch) {
		setBounds(
				pitch.x + (pitch.width - HANDLE_WIDTH) / 2,
				pitch.y + pitch.height - HANDLE_HEIGHT / 2,
				HANDLE_WIDTH, HANDLE_HEIGHT);
	}
}