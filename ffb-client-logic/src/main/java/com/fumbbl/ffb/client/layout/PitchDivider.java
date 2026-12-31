package com.fumbbl.ffb.client.layout;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.FantasyFootballClient;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

final class PitchDivider extends JPanel {

	private static final int HANDLE_WIDTH = 40;
	private static final int HANDLE_HEIGHT = 5;
	private static final double DEFAULT_PITCH_FACTOR = 1.0;

	private final FantasyFootballClient client;
	private final CommonProperty pitchFactorProperty;
	private double pitchFactor;
	private final double minPitchFactor;
	private final double maxPitchFactor;

	private final ClientLayoutManager layout;

	PitchDivider(ClientLayoutManager layout, CommonProperty pitchFactorProperty,
			double minPitchFactor, double maxPitchFactor) {
		this.layout = layout;
		this.client = layout.userInterface.getClient();
		this.pitchFactorProperty = pitchFactorProperty;
		this.minPitchFactor = minPitchFactor;
		this.maxPitchFactor = maxPitchFactor;

		double savedFactor = Double.parseDouble(client.getProperty(pitchFactorProperty));
		pitchFactor = Math.min(Math.max(savedFactor, minPitchFactor), maxPitchFactor);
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

				dividerDragged(requestedHeight);
			}

			@Override
			public void mouseReleased(MouseEvent event) {
				savePitchFactor();
			}
		};

		addMouseListener(drag);
		addMouseMotionListener(drag);
	}

	double pitchFactor() {
		return pitchFactor;
	}

	void resetPitchFactor() {
		pitchFactor = DEFAULT_PITCH_FACTOR;
	}

	void savePitchFactor() {
		double saved = Double.parseDouble(client.getProperty(pitchFactorProperty));

		if (pitchFactor != saved) {
			client.setProperty(pitchFactorProperty, Double.toString(pitchFactor));
			client.saveUserSettings(false);
		}
	}

	private void dividerDragged(int requestedHeight) {
		if (requestedHeight <= 0 || requestedHeight >= layout.content.getHeight() - layout.score.getHeight()) {
			return;
		}

		int maximumWidth = layout.userInterface.getWindowSizing().maximumContentWidth();
		double maximumPitchWidth = maximumWidth - 2 * layout.sidebarWidth * layout.runtimeGuiScale();

		if (maximumPitchWidth <= 0) {
			return;
		}

		double maximumFactor = Math.min(maxPitchFactor, maximumPitchWidth / (layout.pitch.width * layout.viewportScale));
		double requestedFactor = requestedHeight / (layout.pitch.height * layout.viewportScale);

		pitchFactor = Math.min(Math.max(requestedFactor, minPitchFactor), maximumFactor);

		layout.resizeWidth();
	}

	void position() {
		Rectangle pitch = SwingUtilities.convertRectangle(
				layout.field.getParent(),
				layout.field.getBounds(),
				getParent());

		setBounds(
				pitch.x + (pitch.width - HANDLE_WIDTH) / 2,
				pitch.y + pitch.height - HANDLE_HEIGHT / 2,
				HANDLE_WIDTH, HANDLE_HEIGHT);
	}
}