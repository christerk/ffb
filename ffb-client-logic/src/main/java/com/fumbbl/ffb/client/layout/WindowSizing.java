package com.fumbbl.ffb.client.layout;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;

public final class WindowSizing {

	private static final double RESIZE_STEP = 1.05;

	private final JFrame window;
	private final JDesktopPane desktop;

	public WindowSizing(JFrame window, JDesktopPane desktop) {
		this.window = window;
		this.desktop = desktop;
	}

	public void grow() {
		scale(RESIZE_STEP);
	}

	public void shrink() {
		scale(1 / RESIZE_STEP);
	}

	private void scale(double factor) {
		window.setExtendedState(JFrame.NORMAL);

		window.setSize(
				(int) Math.round(window.getWidth() * factor),
				(int) Math.round(window.getHeight() * factor));
	}

	public void setContentSize(Dimension size) {
		if (window.getExtendedState() != JFrame.NORMAL) {
			return;
		}

		Rectangle screen = usableScreen();

		desktop.setPreferredSize(size);
		window.pack();

		// Move the window left when expanding beyond the usable screen edge.
		int maximumX = screen.x + screen.width - window.getWidth();

		if (window.getX() > maximumX) {
			window.setLocation(Math.max(screen.x, maximumX), window.getY());
		}
	}

	public void restore(String saved) {
		if (saved == null) {
			return;
		}

		String[] parts = saved.split("x", -1);

		if (parts.length != 2) {
			return;
		}

		try {
			int width = Integer.parseInt(parts[0]);
			int height = Integer.parseInt(parts[1]);

			if (width > 0 && height > 0) {
				window.setSize(width, height);
			}
		} catch (NumberFormatException ignored) {
		}
	}

	public String encode() {
		return window.getWidth() + "x" + window.getHeight();
	}

	private Rectangle usableScreen() {
		GraphicsConfiguration configuration = window.getGraphicsConfiguration();
		Rectangle screen = configuration.getBounds();
		Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);

		screen.x += insets.left;
		screen.y += insets.top;
		screen.width -= insets.left + insets.right;
		screen.height -= insets.top + insets.bottom;

		return screen;
	}

	public int maximumContentWidth() {
		if (window.getExtendedState() != JFrame.NORMAL) {
			return desktop.getWidth();
		}

		int decorations = window.getWidth() - desktop.getWidth();

		return usableScreen().width - decorations;
	}
}