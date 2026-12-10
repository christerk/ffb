package com.fumbbl.ffb.client;

import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.util.OptionalInt;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;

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

	private Rectangle usableScreen(JFrame window) {
		GraphicsConfiguration screen = window.getGraphicsConfiguration();
		Rectangle bounds = screen.getBounds();
		Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);

		return new Rectangle(
				bounds.x + insets.left,
				bounds.y + insets.top,
				bounds.width - insets.left - insets.right,
				bounds.height - insets.top - insets.bottom);
	}

	Dimension windowSizeFor(JFrame window, JDesktopPane desktop,
			Dimension contentSize) {

		return new Dimension(
				contentSize.width + window.getWidth() - desktop.getWidth(),
				contentSize.height + window.getHeight() - desktop.getHeight());
	}

	OptionalInt contentWidthLimit(JFrame window, JDesktopPane desktop) {
		switch (window.getExtendedState()) {
			case JFrame.NORMAL:
				int frameWidthOutsideDesktop = window.getWidth() - desktop.getWidth();
				return OptionalInt.of(usableScreen(window).width - frameWidthOutsideDesktop);
			case JFrame.MAXIMIZED_BOTH:
				return OptionalInt.of(desktop.getWidth());
			default:
				return OptionalInt.empty();
		}
	}

	void applyContentWidth(JFrame window, JDesktopPane desktop, int contentWidth, Dimension minimumContent) {
		if (window.getExtendedState() != JFrame.NORMAL) {
			return;
		}

		if (contentWidth == desktop.getWidth()) {
			updateMinimumSize(window, desktop, minimumContent);
			return;
		}

		Dimension contentSize = new Dimension(contentWidth, desktop.getHeight());
		Dimension size = windowSizeFor(window, desktop, contentSize);
		
		Rectangle screen = usableScreen(window);

		if (size.width <= screen.width) {
			applyWindowSize(window, desktop, size, screen, minimumContent);
		}
	}

	private void updateMinimumSize(JFrame window, JDesktopPane desktop, Dimension minimumContent) {

		Dimension screen = usableScreen(window).getSize();
		Dimension minimum = windowSizeFor(window, desktop, minimumContent);

		window.setMinimumSize(new Dimension(
				Math.min(window.getWidth(), Math.min(minimum.width, screen.width)),
				Math.min(window.getHeight(), Math.min(minimum.height, screen.height))));
	}

	void setWindowSize(JFrame window, JDesktopPane desktop, Dimension desired, Dimension minimumContent) {

		Rectangle screen = usableScreen(window);
		Dimension minimum = windowSizeFor(window, desktop, minimumContent);
		Dimension size = constrain(desired, minimum, screen.getSize());

		applyWindowSize(window, desktop, size, screen, minimumContent);
	}

	private void applyWindowSize(JFrame window, JDesktopPane desktop, Dimension size, Rectangle screen,
			Dimension minimumContent) {

		window.setMinimumSize(null);

		window.setBounds(
				Math.max(screen.x, Math.min(window.getX(), screen.x + screen.width - size.width)),
				Math.max(screen.y, Math.min(window.getY(), screen.y + screen.height - size.height)),
				size.width, size.height);

		window.validate();
		updateMinimumSize(window, desktop, minimumContent);
	}

	void enforceMinimumSize(JFrame window, JDesktopPane desktop, Dimension minimumContent) {

		Dimension minimum = windowSizeFor(window, desktop, minimumContent);

		if ((window.getWidth() < minimum.width || window.getHeight() < minimum.height)
				&& window.getExtendedState() == JFrame.NORMAL) {
			setWindowSize(window, desktop, window.getSize(), minimumContent);
		} else {
			updateMinimumSize(window, desktop, minimumContent);
		}
	}
}
