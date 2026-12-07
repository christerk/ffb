package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.PitchDimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.ui.menu.GameMenuBar;
import com.fumbbl.ffb.client.ui.swing.JComboBox;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.client.ui.swing.Scalable;
import com.fumbbl.ffb.client.util.UiDispatcher;
import com.fumbbl.ffb.util.StringTool;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JInternalFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.event.InternalFrameEvent;
import javax.swing.event.InternalFrameListener;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * @author Kalimar
 */
public abstract class Dialog extends JInternalFrame implements IDialog, MouseListener, InternalFrameListener {

	private IDialogCloseListener fCloseListener;
	private final FantasyFootballClient fClient;
	private boolean fChatInputFocus;
	private DialogKeyGuard keyGuard;
	private boolean blockBackgroundInteraction;
	private boolean backgroundInteractionBlockRegistered;
	private final Map<java.awt.Component, Boolean> backgroundEnabledStates = new IdentityHashMap<>();

	private final JPanel contentPanel;
	private final UiDispatcher uiDispatcher = new UiDispatcher();

	public Dialog(FantasyFootballClient pClient, String pTitle, boolean pCloseable) {
		super(pTitle, false, pCloseable);
		fClient = pClient;
		setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
		addMouseListener(this);
		addInternalFrameListener(this);

		// Initialize the scroll pane and content panel
		contentPanel = new JPanel();
		contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
		JScrollPane scrollPane = new JScrollPane(contentPanel);
		scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

		super.setContentPane(scrollPane);
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	public void showDialog(IDialogCloseListener pCloseListener) {
		fCloseListener = pCloseListener;
		uiDispatcher.runOnUiThreadAndWait(() -> {
			UserInterface userInterface = getClient().getUserInterface();
			fChatInputFocus = userInterface.getChat().hasChatInputFocus();
			userInterface.getDesktop().add(Dialog.this);
			if (blockBackgroundInteraction) {
				if (!backgroundInteractionBlockRegistered) {
					userInterface.beginBackgroundInteractionBlock();
					backgroundInteractionBlockRegistered = true;
				}
				refreshBackgroundInteraction();
			}
			installKeyGuard();
			setVisible(true);
			moveToFront();
			if (fChatInputFocus) {
				userInterface.getChat().requestChatInputFocus();
			}
		});
	}

	public void hideDialog() {
		uiDispatcher.runOnUiThreadAndWait(() -> {
			removeKeyGuard();
			if (isVisible()) {
				setVisible(false);
				UserInterface userInterface = getClient().getUserInterface();
				userInterface.getDesktop().remove(this);
				if (fChatInputFocus) {
					userInterface.getChat().requestChatInputFocus();
				}
			}
			restoreBackgroundInteraction();
			if (backgroundInteractionBlockRegistered) {
				getClient().getUserInterface().endBackgroundInteractionBlock();
				backgroundInteractionBlockRegistered = false;
			}
		});
	}

	protected void setBlockBackgroundInteraction(boolean blockBackgroundInteraction) {
		this.blockBackgroundInteraction = blockBackgroundInteraction;
	}

	public void refreshBackgroundInteraction() {
		if (backgroundInteractionBlockRegistered) {
			restoreBackgroundInteraction();
			disableBackgroundInteraction(getClient().getUserInterface().getRootPane(), this);
		}
	}

	private void disableBackgroundInteraction(Container parent, java.awt.Component dialog) {
		for (java.awt.Component child : parent.getComponents()) {
			if (child == dialog) {
				continue;
			}
			if (child instanceof Container && ((Container) child).isAncestorOf(dialog)) {
				disableBackgroundInteraction((Container) child, dialog);
				continue;
			}
			backgroundEnabledStates.put(child, child.isEnabled());
			child.setEnabled(false);
			if (child instanceof Container) {
				disableBackgroundInteraction((Container) child, dialog);
			}
		}
	}

	private void restoreBackgroundInteraction() {
		backgroundEnabledStates.forEach(java.awt.Component::setEnabled);
		backgroundEnabledStates.clear();
	}

	private void installKeyGuard() {
		removeKeyGuard();
		keyGuard = new DialogKeyGuard(this, System.currentTimeMillis(), keyDelayInMillis());
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyGuard);
	}

	private void removeKeyGuard() {
		if (keyGuard != null) {
			KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyGuard);
			keyGuard = null;
		}
	}

	private long keyDelayInMillis() {
		String delayProperty = getClient().getProperty(CommonProperty.SETTING_DIALOG_KEY_DELAY);
		if (!StringTool.isProvided(delayProperty)) {
			delayProperty = IClientPropertyValue.SETTING_DIALOG_KEY_DELAY_DEFAULT;
		}
		try {
			return Math.max(0, Long.parseLong(delayProperty.trim()));
		} catch (NumberFormatException e) {
			return Long.parseLong(IClientPropertyValue.SETTING_DIALOG_KEY_DELAY_DEFAULT);
		}
	}

	public IDialogCloseListener getCloseListener() {
		return fCloseListener;
	}

	public void updateScale() {
		updateScalableComponents(getContentPane());
		pack();
		positionDialog();
	}

	private void updateScalableComponents(Container container) {
		for (java.awt.Component component : container.getComponents()) {
			if (component instanceof Scalable) {
				((Scalable) component).updateScale();
			}

			if (component instanceof Container) {
				updateScalableComponents((Container) component);
			}
		}
	}

	protected void positionDialog() {
		UserInterface userInterface = getClient().getUserInterface();
		Dimension dialogSize = getSize();
		Rectangle layoutBounds = userInterface.getLayoutBounds();

		Rectangle verticalBounds = centerOnLayout()
				? layoutBounds
				: userInterface.getPitchViewport().viewportBounds();

		int x = layoutBounds.x + (layoutBounds.width - dialogSize.width) / 2;
		int y = Math.max(layoutBounds.y, verticalBounds.y + (verticalBounds.height - dialogSize.height) / 2);

		if (alignToTop()) {
			y = layoutBounds.y + 10;
		}

		setLocation(x, y);
	}

	public void mouseEntered(MouseEvent pMouseEvent) {
		if (getClient().getClientState() != null) {
			getClient().getClientState().hideSelectSquare();
		}
	}

	public void mouseClicked(MouseEvent pMouseEvent) {
	}

	public void mouseExited(MouseEvent pMouseEvent) {
	}

	public void mousePressed(MouseEvent pMouseEvent) {
	}

	public void mouseReleased(MouseEvent pMouseEvent) {
	}

	public void internalFrameActivated(InternalFrameEvent pE) {
		if (getClient().getClientState() != null) {
			getClient().getClientState().hideSelectSquare();
		}
	}

	public void internalFrameClosed(InternalFrameEvent pE) {
	}

	public void internalFrameClosing(InternalFrameEvent pE) {
	}

	public void internalFrameDeactivated(InternalFrameEvent pE) {
	}

	public void internalFrameDeiconified(InternalFrameEvent pE) {
	}

	public void internalFrameIconified(InternalFrameEvent pE) {
	}

	public void internalFrameOpened(InternalFrameEvent pE) {
	}

	protected void addMenuPanel(Container contentPane, CommonProperty menuProperty, String defaultValueKey) {

		if (!StringTool.isProvided(menuProperty)) {
			return;
		}

		GameMenuBar gameMenuBar = getClient().getUserInterface().getGameMenuBar();
		String name = gameMenuBar.menuName(menuProperty);
		Map<String, String> entries = gameMenuBar.menuEntries(menuProperty);

		String selectedValue = entries.get(getClient().getProperty(menuProperty));
		if (!StringTool.isProvided(selectedValue)) {
			selectedValue = entries.get(defaultValueKey);
		}

		JComboBox<String> box = new JComboBox<>(dimensionProvider(), entries.values().toArray(new String[0]));
		box.setSelectedItem(selectedValue);
		box.addActionListener(event -> {
			String newValue = box.getItemAt(box.getSelectedIndex());
			entries.entrySet().stream().filter(entry -> entry.getValue().equalsIgnoreCase(newValue)).map(Map.Entry::getKey).findFirst().ifPresent(
				key -> {
					getClient().setProperty(menuProperty, key);
					getClient().saveUserSettings(true);
				}
			);
		});

		JPanel boxPanel = new JPanel();
		boxPanel.setLayout(new BoxLayout(boxPanel, BoxLayout.X_AXIS));
		boxPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
		boxPanel.add(new JLabel(dimensionProvider(), name));
		boxPanel.add(Box.createHorizontalStrut(5));
		boxPanel.add(box);

		contentPane.add(new JSeparator());
		boxPanel.add(Box.createVerticalStrut(5));
		contentPane.add(new JSeparator());
		contentPane.add(boxPanel);

	}

	protected PitchDimensionProvider dimensionProvider() {
		return getClient().getUserInterface().getPitchDimensionProvider();
	}

	protected FontCache fontCache() {
		return getClient().getUserInterface().getFontCache();
	}

	protected boolean centerOnLayout() {
		return false;
	}

	protected boolean alignToTop() {
		return false;
	}

	@Override
	public void addNotify() {
		super.addNotify();
		// workaround for issue with gtk laf where dropdowns do not communicate their correct size before this point
		// https://stackoverflow.com/a/79707250/1506428
		pack();
	}

	// Override add to route components to the content panel
	@Override
	public void add(java.awt.Component comp, Object constraints) {
		if (contentPanel == null) {
			super.add(comp, constraints);
			return;
		}
		contentPanel.add(comp, constraints);
	}

	@Override
	public void pack() {
		Rectangle layoutBounds = getClient().getUserInterface().getLayoutBounds();

		int maxWidth = (int) (layoutBounds.width * 0.9);
		int maxHeight = (int) (layoutBounds.height * 0.9);

		super.pack();

		Dimension currentSize = getSize();
		int width = Math.min(currentSize.width, maxWidth);
		int height = Math.min(currentSize.height, maxHeight);
		setSize(width, height);
	}

	@Override
	public Container getContentPane() {
		return this.contentPanel;
	}
}
