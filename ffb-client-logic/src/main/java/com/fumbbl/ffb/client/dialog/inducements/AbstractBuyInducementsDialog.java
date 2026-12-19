package com.fumbbl.ffb.client.dialog.inducements;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.dialog.Dialog;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.client.ui.swing.JTable;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.inducement.Inducement;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.Usage;
import com.fumbbl.ffb.mechanics.GameMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.*;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.GameOptionInt;
import com.fumbbl.ffb.option.IGameOption;
import com.fumbbl.ffb.util.StringTool;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class AbstractBuyInducementsDialog extends Dialog implements ActionListener, KeyListener {
	protected JButton resetButton;
	protected JButton okButton;
	protected int mercExtraCost;
	protected int mercSkillCost;
	private JTable fTableStarPlayers;
	private StarPlayerTableModel fTableModelStarPlayers;

	private JTable tableInfamousStaff;
	private InfamousStaffTableModel tableModelInfamousStaff;

	private JTable fTableMercenaries;
	private MercenaryTableModel fTableModelMercenaries;
	private final Set<DropDownPanel> fPanels = new HashSet<>();
	private final String fTeamId;
	private final Roster fRoster;
	private final Team fTeam;
	private int maximumGold;


	public AbstractBuyInducementsDialog(FantasyFootballClient client, String title, String teamId, int availableGold,
																			boolean closeable) {
		super(client, title, closeable);
		maximumGold = availableGold;
		setAvailableGold(maximumGold);
		fTeamId = teamId;
		if (client.getGame().getTeamHome().getId().equals(fTeamId)) {
			fRoster = client.getGame().getTeamHome().getRoster();
			fTeam = client.getGame().getTeamHome();
		} else {
			fRoster = client.getGame().getTeamAway().getRoster();
			fTeam = client.getGame().getTeamAway();
		}

		GameOptions gameOptions = client.getGame().getOptions();

		mercExtraCost =
			((GameOptionInt) gameOptions.getOptionWithDefault(GameOptionId.INDUCEMENT_MERCENARIES_EXTRA_COST)).getValue();
		mercSkillCost =
			((GameOptionInt) gameOptions.getOptionWithDefault(GameOptionId.INDUCEMENT_MERCENARIES_SKILL_COST)).getValue();
	}

	@Override
	public void updateScale() {
		if (fTableStarPlayers != null) {
			fTableModelStarPlayers.updateScale();
			updatePlayerTableSize(fTableStarPlayers, 148);
		}

		if (tableInfamousStaff != null) {
			tableModelInfamousStaff.updateScale();
			updatePlayerTableSize(tableInfamousStaff, 55);
		}

		if (fTableMercenaries != null) {
			fTableModelMercenaries.updateScale();
			updateMercenaryTableSize();
		}

		super.updateScale();
	}

	@Override
	public void pack() {
		for (DropDownPanel panel : fPanels) {
			panel.updateSize();
		}

		super.pack();
	}

	private void updatePlayerTableSize(JTable playerTable, int height) {
		playerTable.getColumnModel().getColumn(0).setPreferredWidth(dimensionProvider().scale(30));
		playerTable.getColumnModel().getColumn(1).setPreferredWidth(dimensionProvider().scale(50));
		playerTable.getColumnModel().getColumn(2).setPreferredWidth(dimensionProvider().scale(270));
		playerTable.getColumnModel().getColumn(3).setPreferredWidth(dimensionProvider().scale(100));
		playerTable.setRowHeight(dimensionProvider().dimension(Component.MAX_ICON).height + 2);
		playerTable.setPreferredScrollableViewportSize(dimensionProvider().scale(new Dimension(350, height)));
	}

	private void updateMercenaryTableSize() {
		fTableMercenaries.getColumnModel().getColumn(0).setPreferredWidth(dimensionProvider().scale(30));
		fTableMercenaries.getColumnModel().getColumn(1).setPreferredWidth(dimensionProvider().scale(50));
		fTableMercenaries.getColumnModel().getColumn(2).setPreferredWidth(dimensionProvider().scale(150));
		fTableMercenaries.getColumnModel().getColumn(3).setPreferredWidth(dimensionProvider().scale(100));
		fTableMercenaries.getColumnModel().getColumn(4).setPreferredWidth(dimensionProvider().scale(120));
		fTableMercenaries.setRowHeight(dimensionProvider().dimension(Component.MAX_ICON).height + 2);
		fTableMercenaries.setPreferredScrollableViewportSize(dimensionProvider().scale(new Dimension(350, 148)));
	}

	protected JPanel buildInducementPanel(GameOptions gameOptions) {

		JPanel leftPanel = buildLeftPanel(gameOptions);
		JPanel rightPanel = buildRightPanel(gameOptions);

		JPanel centerPanel = new JPanel();
		centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.X_AXIS));
		centerPanel.add(leftPanel);
		int ten = dimensionProvider().scale(10);
		centerPanel.add(Box.createHorizontalStrut(ten));
		centerPanel.add(rightPanel);

		centerPanel.setBorder(BorderFactory.createEmptyBorder(ten, ten, ten, ten));

		return centerPanel;
	}

	protected JPanel buttonPanel() {
		resetButton = new JButton(dimensionProvider(), "Reset");
		resetButton.addActionListener(this);
		resetButton.addKeyListener(this);
		resetButton.setMnemonic((int) 'R');

		okButton = new JButton(dimensionProvider(), "Buy & Close");
		okButton.addActionListener(this);
		okButton.addKeyListener(this);
		okButton.setMnemonic((int) 'B');

		JPanel buttonPanel = new JPanel();
		buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.X_AXIS));
		buttonPanel.add(okButton);
		int five = dimensionProvider().scale(5);
		buttonPanel.add(Box.createHorizontalStrut(five));
		buttonPanel.add(resetButton);
		buttonPanel.setBorder(BorderFactory.createEmptyBorder(five, five, five, five));

		return buttonPanel;
	}

	protected JPanel buildLeftPanel(GameOptions gameOptions) {
		return buildLeftPanel(gameOptions, true);
	}

	protected JPanel buildLeftPanel(GameOptions gameOptions, boolean includeLabel) {

		int verticalStrut = dimensionProvider().scale(10);

		JPanel leftPanel = new JPanel();
		leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));

		if (includeLabel) {
			JPanel labelPanel = new JPanel();
			labelPanel.setLayout(new BoxLayout(labelPanel, BoxLayout.X_AXIS));
			labelPanel.add(new JLabel(dimensionProvider(), "Inducements:"));
			labelPanel.add(Box.createHorizontalGlue());

			leftPanel.add(labelPanel);
		}
		leftPanel.add(Box.createVerticalStrut(verticalStrut));

		GameMechanic mechanic =
			((GameMechanic) getClient().getGame().getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.GAME.name()));

		((InducementTypeFactory) gameOptions.getGame().getFactory(FactoryType.Factory.INDUCEMENT_TYPE)).allTypes().stream()
			.filter(type -> !mechanic.explicitlySelectedInducements().containsAll(type.getUsages()))
			.forEach(type -> createPanel(type, leftPanel, verticalStrut, gameOptions));

		leftPanel.add(Box.createVerticalGlue());

		return leftPanel;

	}
	protected JPanel buildRightPanel(GameOptions gameOptions) {
		return buildRightPanel(gameOptions, false);
	}

	protected JPanel buildRightPanel(GameOptions gameOptions, boolean addPadding) {

		// Right Panel
		JPanel rightPanel = new JPanel();
		rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));

		if (addPadding) {
			int verticalStrut = dimensionProvider().scale(10);
			rightPanel.add(Box.createVerticalStrut(verticalStrut));
		}

		fTableModelStarPlayers = new StarPlayerTableModel(this, gameOptions);
		int maxStars = ((GameOptionInt) gameOptions.getOptionWithDefault(GameOptionId.INDUCEMENT_STARS_MAX)).getValue();

		if (maxStars > 0) {

			fTableStarPlayers = new StarPlayerTable(dimensionProvider(), fTableModelStarPlayers);
			configureTable(rightPanel, fTableStarPlayers, fTableModelStarPlayers,
				"Star Players (varying Gold 0-" + maxStars + "):", 148);
		}

		tableModelInfamousStaff = new InfamousStaffTableModel(this, gameOptions);
		int maxStaff = ((GameOptionInt) gameOptions.getOptionWithDefault(GameOptionId.INDUCEMENT_STAFF_MAX)).getValue();

		int verticalStrut = dimensionProvider().scale(10);
		if (maxStaff > 0) {
			tableInfamousStaff = new InfamousStaffTable(dimensionProvider(), tableModelInfamousStaff);
			if (tableModelInfamousStaff.getRowCount() > 0) {
				rightPanel.add(Box.createVerticalStrut(verticalStrut));
				configureTable(rightPanel, tableInfamousStaff, tableModelInfamousStaff,
					"Infamous Coaching Staff (varying Gold 0-" + maxStaff + "):", 55);
			}
		}

		fTableModelMercenaries = new MercenaryTableModel(this, gameOptions);

		int maxMercs =
			((GameOptionInt) gameOptions.getOptionWithDefault(GameOptionId.INDUCEMENT_MERCENARIES_MAX)).getValue();
		if (maxMercs > 0) {
			fTableMercenaries = new MercenaryTable(dimensionProvider(), fTableModelMercenaries);
			fTableMercenaries.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
			fTableMercenaries.getSelectionModel().addListSelectionListener(pE -> {
				if (!pE.getValueIsAdjusting()) {
					int selectedRowIndex = fTableMercenaries.getSelectionModel().getLeadSelectionIndex();
					if (selectedRowIndex >= 0) {
						getClient().getClientData()
							.setSelectedPlayer((Player<?>) fTableModelMercenaries.getValueAt(selectedRowIndex, 5));
						getClient().getUserInterface().refreshSideBars();
					}
				}
			});
			DefaultTableCellRenderer mercAlignedRenderer = new DefaultTableCellRenderer();
			mercAlignedRenderer.setHorizontalAlignment(JLabel.RIGHT);
			fTableMercenaries.getColumnModel().getColumn(3).setCellRenderer(mercAlignedRenderer);
			updateMercenaryTableSize();
			JScrollPane scrollPaneMec = new JScrollPane(fTableMercenaries);
			JPanel mecLabel = new JPanel();
			mecLabel.setLayout(new BoxLayout(mecLabel, BoxLayout.X_AXIS));
			mecLabel.add(new JLabel(dimensionProvider(), "Mercenaries (varying Gold):"));
			mecLabel.add(Box.createHorizontalGlue());

			rightPanel.add(Box.createVerticalStrut(verticalStrut));

			rightPanel.add(mecLabel);
			rightPanel.add(Box.createVerticalStrut(verticalStrut));
			rightPanel.add(scrollPaneMec);
			rightPanel.add(Box.createVerticalGlue());
		}
		return rightPanel;

	}

	private void configureTable(JPanel rightPanel, JTable playerTable, AbstractTableModel tableModel, String label,
															int height) {
		playerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		playerTable.getSelectionModel().addListSelectionListener(pE -> {
			if (!pE.getValueIsAdjusting()) {
				int selectedRowIndex = playerTable.getSelectionModel().getLeadSelectionIndex();
				if (selectedRowIndex >= 0) {
					getClient().getClientData().setSelectedPlayer((Player<?>) tableModel.getValueAt(selectedRowIndex, 4));
					getClient().getUserInterface().refreshSideBars();
				}
			}
		});
		DefaultTableCellRenderer rightAlignedRenderer = new DefaultTableCellRenderer();
		rightAlignedRenderer.setHorizontalAlignment(JLabel.RIGHT);
		playerTable.getColumnModel().getColumn(3).setCellRenderer(rightAlignedRenderer);
		updatePlayerTableSize(playerTable, height);
		JScrollPane scrollPane = new JScrollPane(playerTable);

		JPanel labelPanel = new JPanel();
		labelPanel.setLayout(new BoxLayout(labelPanel, BoxLayout.X_AXIS));
		labelPanel.add(new JLabel(dimensionProvider(), label));
		labelPanel.add(Box.createHorizontalGlue());

		rightPanel.add(labelPanel);
		rightPanel.add(Box.createVerticalStrut(dimensionProvider().scale(10)));
		rightPanel.add(scrollPane);
		rightPanel.add(Box.createVerticalGlue());
	}


	private void createPanel(InducementType pInducementType, JPanel pAddToPanel, int pVertStrut,
													 GameOptions gameOptions) {
		int maxCount = pInducementType.availability(fTeam, gameOptions);
		if (maxCount <= 0) {
			return;
		}
		int cost = findInducementCost(fTeam, pInducementType, gameOptions);
		DropDownPanel panel =
			new DropDownPanel(dimensionProvider(), pInducementType, maxCount, pInducementType.getDescription(), cost, this,
				getAvailableGold());
		pAddToPanel.add(panel);
		if (pVertStrut > 0) {
			pAddToPanel.add(Box.createVerticalStrut(pVertStrut));
		}
		fPanels.add(panel);
	}

	public int findInducementCost(Team team, InducementType pInducement, GameOptions gameOptions) {

		IGameOption gameOption = gameOptions.getOptionWithDefault(pInducement.getActualCostId(team));

		if (gameOption instanceof GameOptionInt) {
			return ((GameOptionInt) gameOption).getValue();
		}

		return 0;
	}

	protected void recalculateGold() {
		int cost = 0;
		for (DropDownPanel pan : fPanels) {
			cost += pan.getCurrentCost();
		}
		for (int i = 0; i < fTableModelStarPlayers.getRowCount(); i++) {
			if ((Boolean) fTableModelStarPlayers.getValueAt(i, 0)) {
				cost += ((Player<?>) fTableModelStarPlayers.getValueAt(i, 4)).getPosition().getCost();
			}
		}
		for (int i = 0; i < tableModelInfamousStaff.getRowCount(); i++) {
			if ((Boolean) tableModelInfamousStaff.getValueAt(i, 0)) {
				cost += ((Player<?>) tableModelInfamousStaff.getValueAt(i, 4)).getPosition().getCost();
			}
		}
		for (int i = 0; i < fTableModelMercenaries.getRowCount(); i++) {
			if ((Boolean) fTableModelMercenaries.getValueAt(i, 0)) {
				cost += ((Player<?>) fTableModelMercenaries.getValueAt(i, 5)).getPosition().getCost();
				cost += mercExtraCost;
				String skillSlot = ((String) fTableModelMercenaries.getValueAt(i, 4));
				if (StringTool.isProvided(skillSlot)) {
					cost += mercSkillCost;
				}
			}
		}
		setAvailableGold(maximumGold - cost);
		for (DropDownPanel pan1 : fPanels) {
			pan1.availableGoldChanged(getAvailableGold());
		}
		updateInducementSelectionAvailability();
		updateGoldValue();
	}

	protected void resetPanels() {
		for (int i = 0; i < fTableStarPlayers.getRowCount(); i++) {
			fTableModelStarPlayers.setValueAt(false, i, 0);
		}
		for (int i = 0; i < tableInfamousStaff.getRowCount(); i++) {
			tableModelInfamousStaff.setValueAt(false, i, 0);
		}
		for (int i = 0; i < fTableModelMercenaries.getRowCount(); i++) {
			fTableModelMercenaries.setValueAt(false, i, 0);
		}
		setAvailableGold(maximumGold);
		for (DropDownPanel pan : fPanels) {
			pan.reset(getMaximumGold());
		}
	}


	protected int getMaximumGold() {
		return maximumGold;
	}

	public void setMaximumGold(int maximumGold) {
		this.maximumGold = maximumGold;
	}

	protected abstract int getAvailableGold();

	protected abstract void setAvailableGold(int availableGold);


	public String[] getSelectedStarPlayerIds() {
		List<String> starPlayerPositionIds = new ArrayList<>();
		if (fTableModelStarPlayers != null) {
			for (int i = 0; i < fTableModelStarPlayers.getRowCount(); i++) {
				if ((Boolean) fTableModelStarPlayers.getValueAt(i, 0)) {
					Player<?> starPlayer = (Player<?>) fTableModelStarPlayers.getValueAt(i, 4);
					starPlayerPositionIds.add(starPlayer.getPositionId());
				}
			}
		}
		return starPlayerPositionIds.toArray(new String[0]);
	}

	public String[] getSelectedStaffIds() {
		List<String> staffIds = new ArrayList<>();
		if (tableModelInfamousStaff != null) {
			for (int i = 0; i < tableModelInfamousStaff.getRowCount(); i++) {
				if ((Boolean) tableModelInfamousStaff.getValueAt(i, 0)) {
					Player<?> starPlayer = (Player<?>) tableModelInfamousStaff.getValueAt(i, 4);
					staffIds.add(starPlayer.getPositionId());
				}
			}
		}
		return staffIds.toArray(new String[0]);
	}

	public String[] getSelectedMercenaryIds() {
		List<String> mercenaryPositionIds = new ArrayList<>();
		if (fTableMercenaries != null) {
			for (int i = 0; i < fTableModelMercenaries.getRowCount(); i++) {
				if ((Boolean) fTableModelMercenaries.getValueAt(i, 0)) {
					Player<?> mercenary = (Player<?>) fTableModelMercenaries.getValueAt(i, 5);
					mercenaryPositionIds.add(mercenary.getPositionId());
				}
			}
		}
		return mercenaryPositionIds.toArray(new String[0]);
	}

	public Skill[] getSelectedMercenarySkills() {
		List<Skill> mercenarySkills = new ArrayList<>();
		for (int i = 0; i < fTableModelMercenaries.getRowCount(); i++) {
			if ((Boolean) fTableModelMercenaries.getValueAt(i, 0)) {
				Skill mercenarySkill = getClient().getGame().getRules().<SkillFactory>getFactory(FactoryType.Factory.SKILL)
					.forName((String) fTableModelMercenaries.getValueAt(i, 4));
				mercenarySkills.add(mercenarySkill);
			}
		}
		return mercenarySkills.toArray(new Skill[0]);
	}

	public int getFreeSlotsInRoster() {
		int freeSlots = 16 - fTeam.getNrOfAvailablePlayers();
		freeSlots -= fTableModelStarPlayers.getCheckedRows();
		freeSlots -= fTableModelMercenaries.getCheckedRows();
		if (freeSlots < 0) {
			freeSlots = 0;
		}
		return freeSlots;
	}

	public InducementSet getSelectedInducements() {
		InducementSet indSet = new InducementSet();
		for (DropDownPanel pan : fPanels) {
			if (pan.getSelectedAmount() > 0) {
				indSet.addInducement(new Inducement(pan.getInducementType(), pan.getSelectedAmount()));
			}
		}
		InducementTypeFactory factory = getClient().getGame().getFactory(FactoryType.Factory.INDUCEMENT_TYPE);
		factory.allTypes().stream().filter(type -> type.hasUsage(Usage.STAR)).findFirst().ifPresent(type -> {
			String[] starPlayerIds = getSelectedStarPlayerIds();
			if (starPlayerIds.length > 0) {
				indSet.addInducement(new Inducement(type, starPlayerIds.length));
			}
		});
		factory.allTypes().stream().filter(type -> type.hasUsage(Usage.STAFF)).findFirst().ifPresent(type -> {
			String[] staffIds = getSelectedStaffIds();
			if (staffIds.length > 0) {
				indSet.addInducement(new Inducement(type, staffIds.length));
			}
		});
		factory.allTypes().stream().filter(type -> type.hasUsage(Usage.LONER)).findFirst().ifPresent(type -> {
			String[] mercenaryIds = getSelectedMercenaryIds();
			if (mercenaryIds.length > 0) {
				indSet.addInducement(new Inducement(type, mercenaryIds.length));
			}
		});
		return indSet;
	}

	protected abstract void updateGoldValue();

	public String getTeamId() {
		return fTeamId;
	}

	public Team getTeam() {
		return fTeam;
	}

	public Roster getRoster() {
		return fRoster;
	}

	public void actionPerformed(ActionEvent pActionEvent) {
		if ((pActionEvent.getSource() == okButton)) {
			onOkButtonPressed();
		} else if (pActionEvent.getSource() == resetButton) {
			resetPanels();
		} else {
			recalculateGold();
		}
	}

	/**
	 * Hook that is invoked when the coach presses the buy & close button. Subclasses may override this to ask for
	 * confirmation before the dialog is actually closed and only call {@link #close()} when the coach confirms.
	 */
	protected void onOkButtonPressed() {
		close();
	}

	/**
	 * Closes the dialog by notifying the registered close listener.
	 */
	protected void close() {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	/**
	 * Enables or disables the dialog buttons. Used to keep the buttons inactive while a confirmation dialog is visible.
	 */
	protected void setButtonsEnabled(boolean enabled) {
		if (okButton != null) {
			okButton.setEnabled(enabled);
		}
		if (resetButton != null) {
			resetButton.setEnabled(enabled);
		}
	}

	/**
	 * Returns the cost of the cheapest inducement (regular inducement, star player, infamous staff or mercenary) that the
	 * coach could still add given the current selection, or {@link Integer#MAX_VALUE} if nothing more can be bought.
	 */
	protected int cheapestAvailableInducementCost() {
		int cheapest = Integer.MAX_VALUE;
		for (DropDownPanel panel : fPanels) {
			if (panel.canBuyMore()) {
				cheapest = Math.min(cheapest, panel.getCost());
			}
		}
		boolean rosterHasSpace = getFreeSlotsInRoster() > 0;
		for (InducementTableModel tableModel : Arrays.asList(fTableModelStarPlayers, tableModelInfamousStaff,
			fTableModelMercenaries)) {
			if (tableModel != null && (rosterHasSpace || !tableModel.requiresFreeRosterSlot())
				&& tableModel.canBuyAnother()) {
				cheapest = Math.min(cheapest, tableModel.cheapestUnselectedCost());
			}
		}
		return cheapest;
	}

	public boolean inducementSelected(Usage usage) {
		return fPanels.stream().anyMatch(panel ->
			panel.getInducementType().hasUsage(usage) && panel.getSelectedAmount() > 0);
	}

	public boolean starWithKeywordSelected(Keyword keyword) {
		if (fTableModelStarPlayers != null) {
			for (int i = 0; i < fTableModelStarPlayers.getRowCount(); i++) {
				if ((Boolean) fTableModelStarPlayers.getValueAt(i, 0)) {
					Player<?> starPlayer = (Player<?>) fTableModelStarPlayers.getValueAt(i, 4);
					if (starPlayer.getPosition().getKeywords().contains(keyword)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private void updateInducementSelectionAvailability() {
		boolean bugmanStarSelected = starWithKeywordSelected(Keyword.BUGMAN);
		for (DropDownPanel panel : fPanels) {
			if (panel.getInducementType().hasUsage(Usage.BUGMAN)) {
				panel.setSelectionEnabled(!bugmanStarSelected);
			}
		}
	}

}
