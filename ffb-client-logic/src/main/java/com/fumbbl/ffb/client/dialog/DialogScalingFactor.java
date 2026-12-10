package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.dialog.DialogId;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import javax.swing.event.InternalFrameEvent;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class DialogScalingFactor extends Dialog {

	private static final int SLIDER_FACTOR = 20;
	private final JLabel guiLabel;
	private final double initialGuiScale;
	private final Timer previewTimer;
	private double selectedGuiScale;
	private double previewedGuiScale;
	private Double confirmedGuiScale;

	public DialogScalingFactor(FantasyFootballClient client) {

		super(client, "GUI Scale", true);
		UserInterface userInterface = client.getUserInterface();
		UiDimensionProvider dimensions = userInterface.getUiDimensionProvider();
		initialGuiScale = userInterface.getGuiScalePreference();
		selectedGuiScale = initialGuiScale;
		previewedGuiScale = initialGuiScale;
		previewTimer = new Timer(100, event -> preview());
		previewTimer.setRepeats(false);

		int initialStep = (int) Math.round(initialGuiScale * SLIDER_FACTOR);
		JSlider guiSlider = new JSlider((int) (LayoutSettings.MIN_GUI_SCALE * SLIDER_FACTOR),
				(int) (LayoutSettings.MAX_GUI_SCALE * SLIDER_FACTOR), initialStep);
		guiLabel = new JLabel(dimensions, "");
		guiSlider.addChangeListener(event -> {
			double scale = (double) guiSlider.getValue() / SLIDER_FACTOR;
			if (Math.round(selectedGuiScale * SLIDER_FACTOR) != guiSlider.getValue()) {
				selectedGuiScale = scale;
				updateSettingLabel();
				queuePreview();
			}
		});

		JButton confirmButton = new JButton(dimensions, "Confirm");
		confirmButton.addActionListener(event -> confirm());
		JButton cancelButton = new JButton(dimensions, "Cancel");
		cancelButton.addActionListener(event -> internalFrameClosing(null));

		// Arrange the controls.
		JPanel settingPanel = new JPanel(new GridBagLayout());
		settingPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.insets = new Insets(2, 2, 2, 2);
		constraints.anchor = GridBagConstraints.WEST;
		constraints.gridx = 0;
		constraints.gridy = 0;
		settingPanel.add(new JLabel(dimensions, "GUI scale"), constraints);
		constraints.gridx = 1;
		constraints.gridy = 0;
		constraints.weightx = 1;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		settingPanel.add(guiSlider, constraints);
		constraints.gridx = 2;
		constraints.gridy = 0;
		constraints.weightx = 0;
		constraints.fill = GridBagConstraints.NONE;
		constraints.anchor = GridBagConstraints.EAST;
		settingPanel.add(guiLabel, constraints);
		constraints.gridy = 1;
		JPanel buttons = new JPanel();
		buttons.add(cancelButton);
		buttons.add(confirmButton);
		constraints.gridx = 0;
		constraints.gridwidth = 3;
		settingPanel.add(buttons, constraints);

		getContentPane().setLayout(new BoxLayout(getContentPane(), BoxLayout.Y_AXIS));
		getContentPane().add(settingPanel);

		// Size and center the dialog.
		pack();

		positionDialog();

		updateSettingLabel();

	}

	public DialogId getId() {
		return DialogId.SCALING_FACTOR;
	}

	private void queuePreview() {
		if (!previewTimer.isRunning()) {
			previewTimer.start();
		}
	}

	private void preview() {
		if (selectedGuiScale != previewedGuiScale) {
			getClient().getUserInterface().previewGuiScale(selectedGuiScale);
			previewedGuiScale = selectedGuiScale;
		}
	}

	private void updateSettingLabel() {
		guiLabel.setText(Math.round(selectedGuiScale * 100) + "%");
	}

	private void confirm() {
		previewTimer.stop();
		preview();
		if (selectedGuiScale != initialGuiScale) {
			confirmedGuiScale = selectedGuiScale;
		}
		internalFrameClosing(null);
	}

	@Override
	public void hideDialog() {
		previewTimer.stop();
		if (confirmedGuiScale == null) {
			selectedGuiScale = initialGuiScale;
			preview();
		}
		super.hideDialog();
	}

	@Override
	public void updateScale() {
		// Keep the slider steady while the client previews the new scale.
	}

	public void internalFrameClosing(InternalFrameEvent pE) {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	public Double getConfirmedGuiScale() {
		return confirmedGuiScale;
	}
}
