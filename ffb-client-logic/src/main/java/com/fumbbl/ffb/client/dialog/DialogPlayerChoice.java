package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.PitchViewport;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.model.Player;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.List;

public class DialogPlayerChoice extends Dialog implements ActionListener {

	private static final double MAX_HEIGHT_FACTOR = 0.9;

	private final PlayerCheckList fList;
	private final JButton fButtonSelect;
	private final JButton fButtonCancel;
	private final JLabel countLabel;
	private Player<?>[] fSelectedPlayers;
	private boolean skipped;
	private final int fMinSelects;
	private final int maxSelects;
	private final FieldCoordinate playerCoordinate;

	public DialogPlayerChoice(FantasyFootballClient client, String header, String[] playerIds, String[] descriptions,
	                          int minSelects, int maxSelects, FieldCoordinate playerCoordinate, boolean preSelected) {

		super(client, "Player Choice", false);
		fMinSelects = minSelects;
		this.maxSelects = maxSelects;
		this.playerCoordinate = playerCoordinate;

		fButtonSelect = new JButton(dimensionProvider(), "Select");
		fButtonSelect.setToolTipText("Select the checked player(s)");
		fButtonSelect.addActionListener(this);
		fButtonSelect.setMnemonic((int) 'S');
		fButtonSelect.setEnabled((playerIds.length == 1) || preSelected);

		fButtonCancel = new JButton(dimensionProvider(), "Skip");
		fButtonCancel.setToolTipText("Do not select any player");
		fButtonCancel.addActionListener(this);
		fButtonCancel.setMnemonic((int) 'i');
		countLabel = new JLabel(dimensionProvider());

		fList = new PlayerCheckList(client, playerIds, descriptions, minSelects, maxSelects, preSelected, fButtonSelect,
			this::updateCount);
		fList.setBackground(Color.LIGHT_GRAY);
		fList.addMouseMotionListener(new MouseMotionAdapter() {
			public void mouseMoved(MouseEvent pMouseEvent) {
				int index = fList.locationToIndex(pMouseEvent.getPoint());
				Player<?> player = fList.getPlayerAtIndex(index);
				if (player != null) {
					FieldCoordinate playerCoordinate = getClient().getGame().getFieldModel().getPlayerCoordinate(player);
					getClient().getClientState().hideSelectSquare();
					getClient().getClientState().showSelectSquare(playerCoordinate);
					if (player != getClient().getClientData().getSelectedPlayer()) {
						getClient().getClientData().setSelectedPlayer(player);
						getClient().getUserInterface().refreshSideBars();
					}
				}
			}
		});

		JScrollPane listScroller = new JScrollPane(fList);
		listScroller.setAlignmentX(LEFT_ALIGNMENT);

		JPanel headerPanel = new JPanel();
		headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.X_AXIS));
		JLabel headerLabel = new JLabel(dimensionProvider(), header);
		headerLabel.setReferenceFont(headerLabel.getReferenceFont().deriveFont(Font.BOLD));
		headerPanel.add(headerLabel);
		headerPanel.add(Box.createHorizontalGlue());
		headerPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

		JPanel listPanel = new JPanel();
		listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.X_AXIS));
		listPanel.add(listScroller);
		listPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));

		JPanel textPanel = new JPanel();
		countLabel.setAlignmentX(CENTER_ALIGNMENT);
		textPanel.add(countLabel);
		textPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));
		updateCount(preSelected ? maxSelects : 0);

		JPanel buttonPanel = new JPanel();
		buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.X_AXIS));
		buttonPanel.add(fButtonSelect);
		if (minSelects == 0) {
			buttonPanel.add(Box.createHorizontalStrut(5));
			buttonPanel.add(fButtonCancel);
		}
		buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));

		JPanel centerPane = new JPanel();
		centerPane.setLayout(new BoxLayout(centerPane, BoxLayout.Y_AXIS));
		centerPane.add(headerPanel);
		centerPane.add(listPanel);
		centerPane.add(textPanel);
		centerPane.add(buttonPanel);

		getContentPane().add(centerPane, BorderLayout.CENTER);

		positionDialog();

		addMouseListener(this);

		fList.setSelectedIndex(0);

	}

	@Override
	public void pack() {
		fList.setVisibleRowCount(fList.getModel().getSize());
		invalidateListHierarchy();
		super.pack();
		shrinkListToClientHeight();
	}

	@Override
	protected void positionDialog() {
		if (playerCoordinate != null && !playerCoordinate.isBoxCoordinate()) {
			int offsetX = 1, offsetY = 1;

			if (dimensionProvider().isPitchPortrait()) {
				offsetX = -1;
			}

			PitchViewport pitchViewport = getClient().getUserInterface().getPitchViewport();
			Point onPitch = pitchViewport.worldToScreen(playerCoordinate.getX() + offsetX, playerCoordinate.getY() + offsetY, false);
			int desktopHeight = getClient().getUserInterface().getDesktop().getHeight();
			if (desktopHeight <= 0) {
				desktopHeight = getClient().getUserInterface().getSize().height;
			}
			setLocation(onPitch.x, Math.max(0, Math.min(onPitch.y, desktopHeight - getSize().height)));
		} else {
			super.positionDialog();
		}
	}

	private void shrinkListToClientHeight() {
		int maxHeight = (int) (getClient().getUserInterface().getSize().height * MAX_HEIGHT_FACTOR);
		Rectangle cellBounds = fList.getCellBounds(0, 0);
		if (cellBounds == null || cellBounds.height <= 0) {
			return;
		}
		int overflow = getPreferredSize().height - maxHeight;
		while (overflow > 0 && fList.getVisibleRowCount() > 1) {
			int rowsToRemove = Math.max(1, (int) Math.ceil((double) overflow / cellBounds.height));
			fList.setVisibleRowCount(Math.max(1, fList.getVisibleRowCount() - rowsToRemove));
			invalidateListHierarchy();
			super.pack();
			overflow = getPreferredSize().height - maxHeight;
		}
	}

	private void invalidateListHierarchy() {
		// layout managers cache their sizes, so every ancestor has to be invalidated explicitly to pick up the new
		// row count, as invalidation does not propagate through ancestors that are invalid already
		for (java.awt.Component component = fList; component != null; component = component.getParent()) {
			component.invalidate();
		}
	}

	private void updateCount(int count) {
		StringBuilder text = new StringBuilder("Selected " + count + " of ");
		if (fMinSelects > 0 && fMinSelects < maxSelects) {
			text.append(fMinSelects);
			text.append(" to ");
		} else if (fMinSelects == 0) {
			text.append("max. ");
		}
		text.append(maxSelects);
		countLabel.setText(text.toString());
	}

	public DialogId getId() {
		return DialogId.PLAYER_CHOICE;
	}

	public void actionPerformed(ActionEvent pActionEvent) {
		if (pActionEvent.getSource() == fButtonCancel) {
			skipped = true;
			fSelectedPlayers = new Player[0];
			closeDialog();
		}
		if (pActionEvent.getSource() == fButtonSelect) {
			skipped = false;
			fSelectedPlayers = fList.getSelectedPlayers();
			if (fSelectedPlayers.length >= fMinSelects) {
				closeDialog();
			}
		}
	}

	private void closeDialog() {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	public Player<?>[] getSelectedPlayers() {
		return fSelectedPlayers;
	}

	public boolean isSkipped() {
		return skipped;
	}

	public List<Integer> getSelectedIndexes() {
		return fList.getSelectedIndexes();
	}
}
