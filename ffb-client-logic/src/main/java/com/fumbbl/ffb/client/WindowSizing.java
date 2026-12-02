package com.fumbbl.ffb.client;

import java.awt.Dimension;

class WindowSizing {
	private static final double RESIZE_STEP = 1.05;

	Dimension grow(Dimension current) {
		return scaled(current, RESIZE_STEP);
	}

	Dimension shrink(Dimension current) {
		return scaled(current, 1 / RESIZE_STEP);
	}

	Dimension restore(String saved, Dimension defaults) {
		if (saved != null) {
			String[] parts = saved.split("x", -1);
			if (parts.length == 2) {
				try {
					int width = Integer.parseInt(parts[0]);
					int height = Integer.parseInt(parts[1]);
					if (width > 0 && height > 0) {
						return new Dimension(width, height);
					}
				} catch (NumberFormatException ignored) {
				}
			}
		}
		return new Dimension(defaults);
	}

	String encode(Dimension size) {
		return size.width + "x" + size.height;
	}

	Dimension constrain(Dimension requested, Dimension minimum, Dimension screen) {
		return new Dimension(Math.min(screen.width, Math.max(minimum.width, requested.width)),
			Math.min(screen.height, Math.max(minimum.height, requested.height)));
	}

	private Dimension scaled(Dimension current, double factor) {
		return new Dimension((int) Math.round(current.width * factor), (int) Math.round(current.height * factor));
	}
}
