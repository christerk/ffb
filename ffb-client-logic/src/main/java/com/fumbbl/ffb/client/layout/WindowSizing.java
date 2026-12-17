package com.fumbbl.ffb.client.layout;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import java.awt.Dimension;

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
		desktop.setPreferredSize(size);
		window.pack();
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
}