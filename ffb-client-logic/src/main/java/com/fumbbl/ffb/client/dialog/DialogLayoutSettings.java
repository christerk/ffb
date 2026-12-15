package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.dialog.DialogId;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import javax.swing.event.InternalFrameEvent;
import java.awt.BorderLayout;
import java.awt.GridLayout;

public class DialogLayoutSettings extends Dialog {

	private static final int SLIDER_FACTOR = 20;

	private final JComboBox<ClientLayout> layoutSelector;
	private final JSlider guiSlider;
	private final JLabel guiLabel;
	private final JCheckBox preservePitchSize;
	private final JCheckBox flexiblePortraitResize;
	private final JCheckBox flexibleSquareResize;

	private final Timer previewTimer;
	private boolean confirmed;

	public DialogLayoutSettings(FantasyFootballClient client) {
		super(client, "Layout Settings", true);

		UiDimensionProvider dimensions = client.getUserInterface().getUiDimensionProvider();
		LayoutSettings settings = LayoutSettings.load(client);

		layoutSelector = new JComboBox<>(ClientLayout.values());
		layoutSelector.setSelectedItem(settings.getLayout());

		guiSlider = new JSlider(
				(int) (LayoutSettings.MIN_GUI_SCALE * SLIDER_FACTOR),
				(int) (LayoutSettings.MAX_GUI_SCALE * SLIDER_FACTOR),
				(int) Math.round(settings.getGuiScale() * SLIDER_FACTOR));

		guiLabel = new JLabel(dimensions, "");

		preservePitchSize = new JCheckBox("Preserve pitch size",	settings.isPreservePitchSize());

		flexiblePortraitResize = new JCheckBox("Flexible Portrait resizing",	settings.isFlexiblePortraitResize());

		flexibleSquareResize = new JCheckBox("Flexible Square resizing",	settings.isFlexibleSquareResize());

		previewTimer = new Timer(100, event -> preview());
		previewTimer.setRepeats(false);

		layoutSelector.addActionListener(event -> queuePreview());
		preservePitchSize.addActionListener(event -> queuePreview());
		flexiblePortraitResize.addActionListener(event -> queuePreview());
		flexibleSquareResize.addActionListener(event -> queuePreview());

		guiSlider.addChangeListener(event -> {
			updateSettingLabel();
			queuePreview();
		});

		JButton confirmButton = new JButton(dimensions, "Confirm");
		confirmButton.addActionListener(event -> confirm());

		JButton cancelButton = new JButton(dimensions, "Cancel");
		cancelButton.addActionListener(event -> internalFrameClosing(null));

		JPanel layoutPanel = new JPanel(new BorderLayout(5, 0));
		layoutPanel.add(new JLabel(dimensions, "Client layout"), BorderLayout.WEST);
		layoutPanel.add(layoutSelector, BorderLayout.CENTER);

		JPanel scalePanel = new JPanel(new BorderLayout(5, 0));
		scalePanel.add(new JLabel(dimensions, "GUI scale"), BorderLayout.WEST);
		scalePanel.add(guiSlider, BorderLayout.CENTER);
		scalePanel.add(guiLabel, BorderLayout.EAST);

		JPanel settingPanel = new JPanel(new GridLayout(0, 1, 0, 4));
		settingPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
		settingPanel.add(layoutPanel);
		settingPanel.add(scalePanel);
		settingPanel.add(preservePitchSize);
		settingPanel.add(flexiblePortraitResize);
		settingPanel.add(flexibleSquareResize);

		JPanel buttons = new JPanel();
		buttons.add(cancelButton);
		buttons.add(confirmButton);

		getContentPane().setLayout(new BoxLayout(getContentPane(), BoxLayout.Y_AXIS));
		getContentPane().add(settingPanel);
		getContentPane().add(buttons);

		updateSettingLabel();
		pack();
		positionDialog();
	}

	@Override
	public DialogId getId() {
		return DialogId.LAYOUT_SETTINGS;
	}

	private LayoutSettings selectedSettings() {
		return new LayoutSettings(
				(ClientLayout) layoutSelector.getSelectedItem(),
				(double) guiSlider.getValue() / SLIDER_FACTOR,
				preservePitchSize.isSelected(),
				flexiblePortraitResize.isSelected(),
				flexibleSquareResize.isSelected());
	}

	private void queuePreview() {
		if (!previewTimer.isRunning()) {
			previewTimer.start();
		}
	}

	private void preview() {
		getClient().getUserInterface().setLayout(selectedSettings());
	}

	private void updateSettingLabel() {
		guiLabel.setText(guiSlider.getValue() * 5 + "%");
	}

	private void confirm() {
		previewTimer.stop();

		LayoutSettings settings = selectedSettings();
		FantasyFootballClient client = getClient();

		client.getUserInterface().setLayout(settings);

		client.setProperty(CommonProperty.SETTING_UI_LAYOUT,	settings.getLayout().getPropertyValue());

		client.setProperty(CommonProperty.SETTING_GUI_SCALE_FACTOR,	Double.toString(settings.getGuiScale()));

		client.setProperty(CommonProperty.SETTING_PRESERVE_PITCH_SIZE,
				settings.isPreservePitchSize()
						? IClientPropertyValue.SETTING_PRESERVE_PITCH_SIZE_ON
						: IClientPropertyValue.SETTING_PRESERVE_PITCH_SIZE_OFF);

		client.setProperty(CommonProperty.SETTING_FLEXIBLE_PORTRAIT_RESIZE,
				settings.isFlexiblePortraitResize()
						? IClientPropertyValue.SETTING_FLEXIBLE_PORTRAIT_RESIZE_ON
						: IClientPropertyValue.SETTING_FLEXIBLE_PORTRAIT_RESIZE_OFF);

		client.setProperty(CommonProperty.SETTING_FLEXIBLE_SQUARE_RESIZE,
				settings.isFlexibleSquareResize()
						? IClientPropertyValue.SETTING_FLEXIBLE_SQUARE_RESIZE_ON
						: IClientPropertyValue.SETTING_FLEXIBLE_SQUARE_RESIZE_OFF);

		confirmed = true;
		client.saveUserSettings(false);
		internalFrameClosing(null);
	}

	@Override
	public void hideDialog() {
		previewTimer.stop();

		if (!confirmed) {
			getClient().getUserInterface().setLayout(LayoutSettings.load(getClient()));
		}

		super.hideDialog();
	}

	@Override
	public void updateScale() {
		// Keep the controls steady during preview.
	}

	@Override
	public void internalFrameClosing(InternalFrameEvent event) {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}
}