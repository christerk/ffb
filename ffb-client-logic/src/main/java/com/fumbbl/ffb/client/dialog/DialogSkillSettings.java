package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.CommonPropertyValue;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JComboBox;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.client.ui.swing.ScalableIcon;
import com.fumbbl.ffb.dialog.DialogId;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDesktopPane;
import javax.swing.JPanel;
import javax.swing.JToolTip;
import javax.swing.ToolTipManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.UIManager;

public class DialogSkillSettings extends Dialog implements ActionListener {

	public static final List<CommonProperty> SETTING_PROPERTIES = Collections.unmodifiableList(Arrays.asList(
		CommonProperty.SETTING_RE_ROLL_BALL_AND_CHAIN,
		CommonProperty.SETTING_DODGE_BLOCK));

	private final Map<CommonProperty, Map<String, String>> settingEntries;
	private final Map<CommonProperty, JComboBox<String>> settingBoxes = new LinkedHashMap<>();
	private final Map<CommonProperty, JLabel> settingLabels = new LinkedHashMap<>();
	private final Map<CommonProperty, JLabel> settingHelpLabels = new LinkedHashMap<>();
	private final Map<CommonProperty, Border> defaultBoxBorders = new LinkedHashMap<>();
	private final JButton saveButton;
	private final JButton cancelButton;
	private final boolean closeIfConfigured;
	private final Map<CommonProperty, String> selectedSettings = new LinkedHashMap<>();
	private boolean saved;

	public DialogSkillSettings(FantasyFootballClient client, Map<CommonProperty, Map<String, String>> settingEntries) {
		this(client, settingEntries, false);
	}

	public DialogSkillSettings(FantasyFootballClient client,
	                           Map<CommonProperty, Map<String, String>> settingEntries, boolean required) {
		super(client, "Skill settings", false);
		setBlockBackgroundInteraction(required);
		this.settingEntries = new LinkedHashMap<>();
		for (CommonProperty property : SETTING_PROPERTIES) {
			Map<String, String> entries = settingEntries.get(property);
			this.settingEntries.put(property, entries == null ? Collections.emptyMap() : new LinkedHashMap<>(entries));
		}
		closeIfConfigured = required && this.settingEntries.entrySet().stream().allMatch(entry ->
			isConfigured(entry.getValue(), client.getProperty(entry.getKey())));

		saveButton = new JButton(dimensionProvider(), "Save");
		saveButton.addActionListener(this);
		saveButton.setMnemonic((int) 'S');
		cancelButton = new JButton(dimensionProvider(), "Cancel");
		cancelButton.addActionListener(this);
		cancelButton.setMnemonic((int) 'C');

		JLabel sectionLabel = new JLabel(dimensionProvider(), "Re-Roll settings");
		sectionLabel.setReferenceFont(sectionLabel.getReferenceFont().deriveFont(Font.BOLD));
		sectionLabel.setHorizontalAlignment(JLabel.CENTER);

		for (Map.Entry<CommonProperty, Map<String, String>> entry : this.settingEntries.entrySet()) {
			CommonProperty property = entry.getKey();
			JComboBox<String> settingBox = createComboBox(entry.getValue(), client.getProperty(property));
			JLabel settingLabel = new JLabel(dimensionProvider(),
				client.getUserInterface().getGameMenuBar().menuName(property));
			JLabel helpLabel = new BoundedTooltipLabel(UIManager.getIcon("OptionPane.questionIcon"));
			helpLabel.setToolTipText(createTooltip(property, entry.getValue()));
			settingBoxes.put(property, settingBox);
			settingLabels.put(property, settingLabel);
			settingHelpLabels.put(property, helpLabel);
			defaultBoxBorders.put(property, settingBox.getBorder());
			settingBox.addActionListener(event -> updateSaveState());
		}

		JPanel settingsPanel = new JPanel();
		settingsPanel.setLayout(new GridBagLayout());
		GridBagConstraints sectionConstraints = new GridBagConstraints();
		sectionConstraints.gridx = 0;
		sectionConstraints.gridy = 0;
		sectionConstraints.gridwidth = 3;
		sectionConstraints.fill = GridBagConstraints.HORIZONTAL;
		sectionConstraints.weightx = 1;
		settingsPanel.add(sectionLabel, sectionConstraints);
		int row = 1;
		for (CommonProperty property : settingLabels.keySet()) {
			GridBagConstraints labelConstraints = new GridBagConstraints();
			labelConstraints.gridx = 0;
			labelConstraints.gridy = row;
			labelConstraints.anchor = GridBagConstraints.LINE_START;
			labelConstraints.insets = new Insets(5, 0, 5, 5);
			settingsPanel.add(settingLabels.get(property), labelConstraints);

			GridBagConstraints boxConstraints = new GridBagConstraints();
			boxConstraints.gridx = 1;
			boxConstraints.gridy = row;
			boxConstraints.anchor = GridBagConstraints.LINE_START;
			boxConstraints.fill = GridBagConstraints.HORIZONTAL;
			boxConstraints.weightx = 1;
			boxConstraints.insets = new Insets(5, 0, 5, 0);
			settingsPanel.add(settingBoxes.get(property), boxConstraints);

			GridBagConstraints helpConstraints = new GridBagConstraints();
			helpConstraints.gridx = 2;
			helpConstraints.gridy = row;
			helpConstraints.anchor = GridBagConstraints.CENTER;
			helpConstraints.insets = new Insets(5, 5, 5, 0);
			settingsPanel.add(settingHelpLabels.get(property), helpConstraints);
			row++;
		}
		settingsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		JPanel buttonPanel = new JPanel();
		buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.X_AXIS));
		buttonPanel.add(saveButton);
		if (!required) {
			buttonPanel.add(Box.createHorizontalStrut(5));
			buttonPanel.add(cancelButton);
		}
		buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));

		JPanel contentPanel = new JPanel();
		contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
		contentPanel.add(settingsPanel);
		contentPanel.add(buttonPanel);
		getContentPane().add(contentPanel, BorderLayout.CENTER);

		updateSaveState();

		pack();
		positionDialog();
		addMouseListener(this);
	}

	private JComboBox<String> createComboBox(Map<String, String> entries, String selectedValue) {
		JComboBox<String> box = new JComboBox<>(dimensionProvider(), entries.values().toArray(new String[0]));
		box.setSelectedItem(entries.get(selectedValue));
		return box;
	}

	private class BoundedTooltipLabel extends JLabel {

		private final ToolTipManager toolTipManager = ToolTipManager.sharedInstance();
		private final int defaultDismissDelay = toolTipManager.getDismissDelay();

		private BoundedTooltipLabel(javax.swing.Icon icon) {
			super(dimensionProvider(), icon);

			setIcon(new ScalableIcon(() -> createHelpImage(icon)));
		}

		private BufferedImage createHelpImage(javax.swing.Icon icon) {
			BufferedImage image = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);

			Graphics2D graphics = image.createGraphics();
			icon.paintIcon(this, graphics, 0, 0);
			graphics.dispose();

			return dimensionProvider().scaleImage(image);
		}

		@Override
		protected void processMouseEvent(MouseEvent event) {
			if (event.getID() == MouseEvent.MOUSE_ENTERED) {
				toolTipManager.setDismissDelay(Integer.MAX_VALUE);
			} else if (event.getID() == MouseEvent.MOUSE_EXITED) {
				toolTipManager.setDismissDelay(defaultDismissDelay);
			}
			super.processMouseEvent(event);
		}

		@Override
		public void removeNotify() {
			toolTipManager.setDismissDelay(defaultDismissDelay);
			super.removeNotify();
		}

		@Override
		public JToolTip createToolTip() {
			JToolTip tooltip = new JToolTip() {
				@Override
				public void setTipText(String tipText) {
					super.setTipText(wrapTooltip(tipText));
				}
			};
			tooltip.setComponent(this);
			return tooltip;
		}

		@Override
		public Point getToolTipLocation(MouseEvent event) {
			JDesktopPane desktop = getClient().getUserInterface().getDesktop();
			if (event == null || !desktop.isShowing() || !isShowing()) {
				return null;
			}
			try {
				Point desktopLocation = desktop.getLocationOnScreen();
				Point labelLocation = getLocationOnScreen();
				Rectangle bounds = new Rectangle(desktopLocation, desktop.getSize());
				JToolTip tooltip = createToolTip();
				tooltip.setComponent(this);
				tooltip.setTipText(getToolTipText());
				Dimension tooltipSize = tooltip.getPreferredSize();

				int x = labelLocation.x + event.getX() + 12;
				int y = labelLocation.y + event.getY() + 20;
				if (x + tooltipSize.width > bounds.x + bounds.width) {
					x = bounds.x + bounds.width - tooltipSize.width - 5;
				}
				if (x < bounds.x + 5) {
					x = bounds.x + 5;
				}
				if (y + tooltipSize.height > bounds.y + bounds.height) {
					y = labelLocation.y + event.getY() - tooltipSize.height - 5;
				}
				if (y < bounds.y + 5) {
					y = bounds.y + 5;
				}
				return new Point(x - labelLocation.x, y - labelLocation.y);
			} catch (java.awt.IllegalComponentStateException exception) {
				return null;
			}
		}

		private String wrapTooltip(String tipText) {
			if (tipText == null) {
				return null;
			}
			JDesktopPane desktop = getClient().getUserInterface().getDesktop();
			int desktopWidth = desktop.getWidth();
			if (desktopWidth <= 0) {
				desktopWidth = getClient().getUserInterface().getSize().width;
			}
			int width = Math.max(1, desktopWidth - 20);
			JToolTip naturalTooltip = new JToolTip();
			naturalTooltip.setComponent(this);
			naturalTooltip.setTipText(tipText);
			if (naturalTooltip.getPreferredSize().width <= width) {
				return tipText;
			}
			String content = tipText.startsWith("<html>") ? tipText.substring(6) : tipText;
			if (content.endsWith("</html>")) {
				content = content.substring(0, content.length() - 7);
			}
			return "<html><body width='" + width + "'>" + content + "</body></html>";
		}
	}

	private String createTooltip(CommonProperty property, Map<String, String> entries) {
		Map<String, String> descriptions = descriptions(property);
		StringBuilder tooltip = new StringBuilder("<html>");
		for (Map.Entry<String, String> entry : entries.entrySet()) {
			if (tooltip.length() > "<html>".length()) {
				tooltip.append("<br>");
			}
			tooltip.append("<b>").append(entry.getValue()).append("</b>: ")
				.append(descriptions.getOrDefault(entry.getKey(), ""));
		}
		return tooltip.append("</html>").toString();
	}

	private Map<String, String> descriptions(CommonProperty property) {
		Map<String, String> descriptions = new LinkedHashMap<>();
		if (CommonProperty.SETTING_RE_ROLL_BALL_AND_CHAIN.equals(property)) {
			descriptions.put(CommonPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_ALWAYS,
				"Ask before using an available re-roll on any scatter.");
			descriptions.put(CommonPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NO_OPPONENT,
				"Ask if the scatter does not hit an opponent.");
			descriptions.put(CommonPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_TEAM_MATE,
				"Ask only if the scatter hits a team-mate.");
			descriptions.put(CommonPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NEVER,
				"Do not ask or use an available re-roll.");
		} else if (CommonProperty.SETTING_DODGE_BLOCK.equals(property)) {
			descriptions.put(CommonPropertyValue.SETTING_DODGE_BLOCK_ALWAYS,
				"Ask whenever Dodge or Watch Out! can be used against a Stumble.");
			descriptions.put(CommonPropertyValue.SETTING_DODGE_BLOCK_WIDE_ZONE,
				"Ask for a forced chain push, a first-turn push into the attacker’s half, or a push into a wide-zone row or a four-square-deep endzone area.");
			descriptions.put(CommonPropertyValue.SETTING_DODGE_BLOCK_SITUATIONAL,
				"Ask for a forced chain push, a first-turn push into the attacker’s half, or a push into a sideline row or end zone.");
			descriptions.put(CommonPropertyValue.SETTING_DODGE_BLOCK_NEVER,
				"Use Dodge or Watch Out! automatically without asking.");
		}
		return descriptions;
	}

	private boolean isConfigured(Map<String, String> entries, String value) {
		return value != null && entries.containsKey(value);
	}

	@Override
	public void showDialog(IDialogCloseListener closeListener) {
		if (closeIfConfigured) {
			if (closeListener != null) {
				closeListener.dialogClosed(this);
			}
			return;
		}
		pack();
		positionDialog();
		super.showDialog(closeListener);
	}

	private void updateSaveState() {
		boolean allSettingsSet = !settingBoxes.isEmpty();
		for (Map.Entry<CommonProperty, JComboBox<String>> entry : settingBoxes.entrySet()) {
			boolean settingSet = entry.getValue().getSelectedIndex() >= 0;
			allSettingsSet &= settingSet;
			highlight(entry.getKey(), !settingSet);
		}
		saveButton.setEnabled(allSettingsSet);
	}

	private void highlight(CommonProperty property, boolean unset) {
		JComboBox<String> settingBox = settingBoxes.get(property);
		settingBox.setBorder(unset
			? BorderFactory.createLineBorder(Color.RED) : defaultBoxBorders.get(property));
	}

	private void closeDialog() {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	private String selectedValue(Map<String, String> entries, JComboBox<String> comboBox) {
		String selectedLabel = comboBox.getSelectedItem();
		return entries.entrySet().stream().filter(entry -> entry.getValue().equals(selectedLabel))
			.map(Map.Entry::getKey).findFirst().orElse(null);
	}

	@Override
	public DialogId getId() {
		return DialogId.SKILL_SETTINGS;
	}

	@Override
	public void actionPerformed(ActionEvent event) {
		if (event.getSource() == saveButton) {
			for (Map.Entry<CommonProperty, JComboBox<String>> entry : settingBoxes.entrySet()) {
				selectedSettings.put(entry.getKey(), selectedValue(settingEntries.get(entry.getKey()), entry.getValue()));
			}
			saved = selectedSettings.size() == settingEntries.size()
				&& selectedSettings.values().stream().allMatch(value -> value != null);
			if (saved) {
				closeDialog();
			}
		} else if (event.getSource() == cancelButton) {
			closeDialog();
		}
	}

	public String getSetting(CommonProperty property) {
		return selectedSettings.get(property);
	}

	public boolean isSaved() {
		return saved;
	}
}
