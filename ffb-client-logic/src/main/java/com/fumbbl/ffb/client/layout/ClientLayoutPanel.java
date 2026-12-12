package com.fumbbl.ffb.client.layout;

import javax.swing.JPanel;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

import static com.fumbbl.ffb.client.layout.ClientLayoutManager.Area.*;

/**
 * Swing panel that applies calculated client layout bounds.
 *
 * This panel uses absolute positioning because component bounds come from
 * ClientLayoutManager rather than Swing layout managers.
 */

public class ClientLayoutPanel extends JPanel {

	private final Component fieldComponent;
	private final Component homeSidebar;
	private final Component awaySidebar;
	private final Component scoreBar;
	private final Component log;
	private final Component chat;
	private final Component logDivider;

	public ClientLayoutPanel(Component fieldComponent, Component homeSidebar, Component awaySidebar,
			Component scoreBar, Component log, Component chat, Component logDivider) {
		super(null);
		this.fieldComponent = fieldComponent;
		this.homeSidebar = homeSidebar;
		this.awaySidebar = awaySidebar;
		this.scoreBar = scoreBar;
		this.log = log;
		this.chat = chat;
		this.logDivider = logDivider;

		add(logDivider);
		add(homeSidebar);
		add(fieldComponent);
		add(awaySidebar);
		add(scoreBar);
		add(log);
		add(chat);
	}

	public void apply(ClientLayoutManager layout, Rectangle2D dividerBounds) {
		Dimension contentSize = layout.viewportSize();
		setPreferredSize(contentSize);
		setSize(contentSize);

		applyBounds(fieldComponent, layout.bounds(FIELD));
		applyBounds(homeSidebar, layout.bounds(HOME_SIDEBAR));
		applyBounds(awaySidebar, layout.bounds(AWAY_SIDEBAR));
		applyBounds(scoreBar, layout.bounds(SCORE));
		applyBounds(log, layout.bounds(LOG));
		applyBounds(chat, layout.bounds(CHAT));
		applyBounds(logDivider, dividerBounds);

		revalidate();
		repaint();
	}

	private void applyBounds(Component component, Rectangle2D bounds) {
		component.setBounds(pixelBounds(bounds));
	}

	public static Rectangle pixelBounds(Rectangle2D bounds) {
		int x = (int) bounds.getX();
		int y = (int) bounds.getY();

		return new Rectangle(x, y,
				(int) bounds.getMaxX() - x,
				(int) bounds.getMaxY() - y);
	}
}
