package com.fumbbl.ffb.client.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;

import javax.swing.JPanel;

public class LogDividerComponent extends JPanel {

	private final IntConsumer onDrag;

	private final MouseAdapter dragListener = new MouseAdapter() {

		private int grabOffset;

		@Override
		public void mousePressed(MouseEvent event) {
			grabOffset = event.getY() - getHeight() / 2;
		}

		@Override
		public void mouseDragged(MouseEvent event) {
			onDrag.accept(event.getYOnScreen() - grabOffset);
		}
	};

	public LogDividerComponent(IntConsumer onDrag) {
		this.onDrag = onDrag;

		setBackground(Color.GRAY);
		setCursor(Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR));

		addMouseListener(dragListener);
		addMouseMotionListener(dragListener);
	}
}