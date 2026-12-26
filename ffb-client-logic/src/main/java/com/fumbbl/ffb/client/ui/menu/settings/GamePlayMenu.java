package com.fumbbl.ffb.client.ui.menu.settings;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.dialog.DialogSkillSettings;
import com.fumbbl.ffb.client.dialog.IDialog;
import com.fumbbl.ffb.client.ui.menu.FfbMenu;
import com.fumbbl.ffb.client.ui.swing.JMenu;
import com.fumbbl.ffb.client.ui.swing.JMenuItem;
import com.fumbbl.ffb.client.ui.swing.JRadioButtonMenuItem;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.UtilGameOption;

import javax.swing.ButtonGroup;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.fumbbl.ffb.CommonProperty.SETTING_AUTOMOVE;
import static com.fumbbl.ffb.CommonProperty.SETTING_BLITZ_TARGET_PANEL;
import static com.fumbbl.ffb.CommonProperty.SETTING_DODGE_BLOCK;
import static com.fumbbl.ffb.CommonProperty.SETTING_GAZE_TARGET_PANEL;
import static com.fumbbl.ffb.CommonProperty.SETTING_MARK_BLITZING_PLAYER;
import static com.fumbbl.ffb.CommonProperty.SETTING_MARK_USED_PLAYERS;
import static com.fumbbl.ffb.CommonProperty.SETTING_OFFENSIVE_FOUL_ASSISTS;
import static com.fumbbl.ffb.CommonProperty.SETTING_RANGEGRID;
import static com.fumbbl.ffb.CommonProperty.SETTING_RE_ROLL_BALL_AND_CHAIN;
import static com.fumbbl.ffb.CommonProperty.SETTING_RIGHT_CLICK_END_ACTION;
import static com.fumbbl.ffb.CommonProperty.SETTING_MARK_ACTING_PLAYER_ACTION;

public class GamePlayMenu extends FfbMenu {

	private JRadioButtonMenuItem fAutomoveOnMenuItem;
	private JRadioButtonMenuItem fAutomoveOffMenuItem;

	private JRadioButtonMenuItem fBlitzPanelOnMenuItem;
	private JRadioButtonMenuItem fBlitzPanelOffMenuItem;

	private JRadioButtonMenuItem gazePanelOnMenuItem;
	private JRadioButtonMenuItem gazePanelOffMenuItem;

	private JRadioButtonMenuItem rightClickEndActionOnMenuItem;
	private JRadioButtonMenuItem rightClickOpensContextMenuItem;
	private JRadioButtonMenuItem rightClickLegacyModeItem;
	private JRadioButtonMenuItem rightClickEndActionOffMenuItem;

	private JRadioButtonMenuItem fRangeGridAlwaysOnMenuItem;
	private JRadioButtonMenuItem fRangeGridToggleMenuItem;

	private JRadioButtonMenuItem markUsedPlayersDefaultMenuItem;
	private JRadioButtonMenuItem markUsedPlayersCheckIconGreenMenuItem;

	private JRadioButtonMenuItem markBlitzingPlayerOnMenuItem;
	private JRadioButtonMenuItem markBlitzingPlayerOffMenuItem;

	private JRadioButtonMenuItem markActingPlayerActionOnMenuItem;
	private JRadioButtonMenuItem markActingPlayerActionOffMenuItem;

	private JMenu reRollBallAndChainPanelMenu;
	private JRadioButtonMenuItem reRollBallAndChainAlwaysMenuItem;
	private JRadioButtonMenuItem reRollBallAndChainNoOpponentMenuItem;
	private JRadioButtonMenuItem reRollBallAndChainTeamMateMenuItem;
	private JRadioButtonMenuItem reRollBallAndChainNeverMenuItem;
	private JMenuItem skillSettingsMenuItem;

	// Player Mode
	private JRadioButtonMenuItem tzPlayerNoneMenuItem;
	private JRadioButtonMenuItem tzPlayerHomeMenuItem;
	private JRadioButtonMenuItem tzPlayerAwayMenuItem;
	private JRadioButtonMenuItem tzPlayerBothMenuItem;
	private JRadioButtonMenuItem tzPlayerPassiveMenuItem;
	private JRadioButtonMenuItem tzPlayerPassiveBothOnSetupMenuItem;

	// Spectator Mode
	private JRadioButtonMenuItem tzSpectatorNoneMenuItem;
	private JRadioButtonMenuItem tzSpectatorHomeMenuItem;
	private JRadioButtonMenuItem tzSpectatorAwayMenuItem;
	private JRadioButtonMenuItem tzSpectatorBothMenuItem;
	private JRadioButtonMenuItem tzSpectatorPassiveMenuItem;
	private JRadioButtonMenuItem tzSpectatorPassiveBothOnSetupMenuItem;

	// No Overlap (global)
	private JRadioButtonMenuItem tzOverlapOffMenuItem;
	private JRadioButtonMenuItem tzOverlapOnMenuItem;

	// Contour (global)
	private JRadioButtonMenuItem tzContourOffMenuItem;
	private JRadioButtonMenuItem tzContourOnMenuItem;

	private Map<CommonProperty, String> menuTitles;
	private Map<CommonProperty, Map<String, String>> menuEntries;

	protected GamePlayMenu(FantasyFootballClient client, DimensionProvider dimensionProvider, StyleProvider styleProvider, LayoutSettings layoutSettings) {
		super("Game Play", client, dimensionProvider, styleProvider, layoutSettings);
		setMnemonic(KeyEvent.VK_G);
	}

	@Override
	public void init() {
		populateMenuMetadata();

		createAutomoveMenu();
		createBlitzPanelMenu();
		createGazePanelMenu();
		createRightClickMenu();
		boolean bb2025 = client.getGame().getOptions().getRulesVersion() == RulesCollection.Rules.BB2025;
		if (!bb2025) {
			createBallAndChainMenu();
		}
		if (bb2025) {
			createSkillSettingsMenu();
		}
		createRangegridMenu();
		createMarkUsedPlayerMenu();
		createMarkBlitzingPlayerMenu();
		createMarkActingPlayerActionMenu();
		createTacklezonesMenu();
	}

	private void populateMenuMetadata() {
		menuTitles = new HashMap<>();
		menuEntries = new HashMap<>();
		menuTitles.put(SETTING_RE_ROLL_BALL_AND_CHAIN, SETTING_RE_ROLL_BALL_AND_CHAIN.getValue());
		Map<String, String> reRollEntries = new LinkedHashMap<>();
		reRollEntries.put(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_ALWAYS, "Always");
		reRollEntries.put(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NO_OPPONENT, "When not hitting an opponent");
		reRollEntries.put(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_TEAM_MATE, "When hitting Team-mate");
		reRollEntries.put(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NEVER, "Never");
		menuEntries.put(SETTING_RE_ROLL_BALL_AND_CHAIN, reRollEntries);

		menuTitles.put(SETTING_DODGE_BLOCK, SETTING_DODGE_BLOCK.getValue());
		Map<String, String> dodgeEntries = new LinkedHashMap<>();
		dodgeEntries.put(IClientPropertyValue.SETTING_DODGE_BLOCK_ALWAYS, "Always");
		dodgeEntries.put(IClientPropertyValue.SETTING_DODGE_BLOCK_WIDE_ZONE, "Widezone & Chainpush");
		dodgeEntries.put(IClientPropertyValue.SETTING_DODGE_BLOCK_SITUATIONAL, "Sideline & Chainpush");
		dodgeEntries.put(IClientPropertyValue.SETTING_DODGE_BLOCK_NEVER, "Never");
		menuEntries.put(SETTING_DODGE_BLOCK, dodgeEntries);

		for (CommonProperty property : CommonProperty.OPTIONAL_MODIFIER_SETTINGS) {
			menuTitles.put(property, property.getValue());
			Map<String, String> modifierEntries = new LinkedHashMap<>();
			modifierEntries.put(IClientPropertyValue.SETTING_OPTIONAL_MODIFIER_ALWAYS, "Always use");
			if (property == CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER) {
				modifierEntries.put(IClientPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK_ARMOUR_BREAK,
					"Ask when it would break armour");
			}
			modifierEntries.put(IClientPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK, "Ask when it changes the result");
			menuEntries.put(property, modifierEntries);
		}

		menuTitles.put(SETTING_OFFENSIVE_FOUL_ASSISTS, SETTING_OFFENSIVE_FOUL_ASSISTS.getValue());
		Map<String, String> foulAssistEntries = new LinkedHashMap<>();
		foulAssistEntries.put(IClientPropertyValue.SETTING_OFFENSIVE_FOUL_ASSISTS_YES, "Yes");
		foulAssistEntries.put(IClientPropertyValue.SETTING_OFFENSIVE_FOUL_ASSISTS_NO, "No");
		menuEntries.put(SETTING_OFFENSIVE_FOUL_ASSISTS, foulAssistEntries);
	}

	@Override
	public boolean refresh() {
		String automoveSetting = client.getProperty(CommonProperty.SETTING_AUTOMOVE);
		fAutomoveOnMenuItem.setSelected(true);
		fAutomoveOffMenuItem.setSelected(IClientPropertyValue.SETTING_AUTOMOVE_OFF.equals(automoveSetting));

		String blitzTargetPanelSetting = client.getProperty(CommonProperty.SETTING_BLITZ_TARGET_PANEL);
		fBlitzPanelOnMenuItem.setSelected(true);
		fBlitzPanelOffMenuItem.setSelected(IClientPropertyValue.SETTING_BLITZ_TARGET_PANEL_OFF.equals(blitzTargetPanelSetting));

		String gazeTargetPanelSetting = client.getProperty(CommonProperty.SETTING_GAZE_TARGET_PANEL);
		gazePanelOnMenuItem.setSelected(true);
		gazePanelOffMenuItem.setSelected(IClientPropertyValue.SETTING_GAZE_TARGET_PANEL_OFF.equals(gazeTargetPanelSetting));

		String rightClickEndActionSetting = client.getProperty(CommonProperty.SETTING_RIGHT_CLICK_END_ACTION);
		rightClickEndActionOffMenuItem.setSelected(true);
		rightClickEndActionOnMenuItem.setSelected(IClientPropertyValue.SETTING_RIGHT_CLICK_END_ACTION_ON.equals(rightClickEndActionSetting));
		rightClickLegacyModeItem.setSelected(IClientPropertyValue.SETTING_RIGHT_CLICK_LEGACY_MODE.equals(rightClickEndActionSetting));
		rightClickOpensContextMenuItem.setSelected(IClientPropertyValue.SETTING_RIGHT_CLICK_OPENS_CONTEXT_MENU.equals(rightClickEndActionSetting));

		String rangeGridSetting = client.getProperty(CommonProperty.SETTING_RANGEGRID);
		fRangeGridToggleMenuItem.setSelected(true);
		fRangeGridAlwaysOnMenuItem.setSelected(IClientPropertyValue.SETTING_RANGEGRID_ALWAYS_ON.equals(rangeGridSetting));

		String markUsedPlayersSetting = client.getProperty(CommonProperty.SETTING_MARK_USED_PLAYERS);
		markUsedPlayersDefaultMenuItem.setSelected(true);
		markUsedPlayersCheckIconGreenMenuItem.setSelected(IClientPropertyValue.SETTING_MARK_USED_PLAYERS_CHECK_ICON_GREEN.equals(markUsedPlayersSetting));

		String markBlitzingPlayerSetting = client.getProperty(CommonProperty.SETTING_MARK_BLITZING_PLAYER);
		markBlitzingPlayerOffMenuItem.setSelected(true);
		markBlitzingPlayerOnMenuItem.setSelected(IClientPropertyValue.SETTING_MARK_BLITZING_PLAYER_ON.equals(markBlitzingPlayerSetting));

		String markActingPlayerActionSetting = client.getProperty(CommonProperty.SETTING_MARK_ACTING_PLAYER_ACTION);
		markActingPlayerActionOffMenuItem.setSelected(true);
		markActingPlayerActionOnMenuItem.setSelected(IClientPropertyValue.SETTING_MARK_ACTING_PLAYER_ACTION_ON.equals(markActingPlayerActionSetting));

		if (reRollBallAndChainPanelMenu != null) {
			boolean askForReRoll = ((GameOptionBoolean) client.getGame().getOptions().getOptionWithDefault(GameOptionId.ALLOW_BALL_AND_CHAIN_RE_ROLL)).isEnabled();
			reRollBallAndChainPanelMenu.setText(askForReRoll ? "Ask to Re-Roll Ball & Chain Movement" : "Ask for Whirling Dervish");
			String reRollSetting = client.getProperty(SETTING_RE_ROLL_BALL_AND_CHAIN);
			reRollBallAndChainAlwaysMenuItem.setSelected(reRollSetting == null
				|| IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_ALWAYS.equals(reRollSetting));
			reRollBallAndChainNoOpponentMenuItem.setSelected(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NO_OPPONENT.equals(reRollSetting));
			reRollBallAndChainTeamMateMenuItem.setSelected(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_TEAM_MATE.equals(reRollSetting));
			reRollBallAndChainNeverMenuItem.setSelected(IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NEVER.equals(reRollSetting));
		}


		// Tacklezone player mode
		String tzPlayerSetting = client.getProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE);
		tzPlayerNoneMenuItem.setSelected(true);
		tzPlayerHomeMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_HOME.equals(tzPlayerSetting));
		tzPlayerAwayMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_AWAY.equals(tzPlayerSetting));
		tzPlayerBothMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_BOTH.equals(tzPlayerSetting));
		tzPlayerPassiveMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE.equals(tzPlayerSetting));
		tzPlayerPassiveBothOnSetupMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE_BOTH_ON_SETUP.equals(tzPlayerSetting));

		// Tacklezone spec mode
		String tzSpectatorSetting = client.getProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE);
		tzSpectatorNoneMenuItem.setSelected(true);
		tzSpectatorHomeMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_HOME.equals(tzSpectatorSetting));
		tzSpectatorAwayMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_AWAY.equals(tzSpectatorSetting));
		tzSpectatorBothMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_BOTH.equals(tzSpectatorSetting));
		tzSpectatorPassiveMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE.equals(tzSpectatorSetting));
		tzSpectatorPassiveBothOnSetupMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE_BOTH_ON_SETUP.equals(tzSpectatorSetting));

		// Tacklezone Overlap
		String tzOverlapSetting = client.getProperty(CommonProperty.SETTING_TACKLEZONES_OVERLAP);
		tzOverlapOffMenuItem.setSelected(true);
		tzOverlapOnMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_OVERLAP_ON.equals(tzOverlapSetting));

		// Tacklezone Contour
		String tzContourSetting = client.getProperty(CommonProperty.SETTING_TACKLEZONES_CONTOUR);
		tzContourOffMenuItem.setSelected(true);
		tzContourOnMenuItem.setSelected(IClientPropertyValue.SETTING_TACKLEZONES_CONTOUR_ON.equals(tzContourSetting));

		return false;
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		javax.swing.JMenuItem source = (javax.swing.JMenuItem) (e.getSource());

		if (source == skillSettingsMenuItem) {
			showSkillSettingsDialog(false);
		}
		if (source == reRollBallAndChainAlwaysMenuItem || source == reRollBallAndChainNoOpponentMenuItem
			|| source == reRollBallAndChainTeamMateMenuItem || source == reRollBallAndChainNeverMenuItem) {
			client.setProperty(SETTING_RE_ROLL_BALL_AND_CHAIN, source.getName());
			client.saveUserSettings(false);
		}

		if (source == fAutomoveOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_AUTOMOVE, IClientPropertyValue.SETTING_AUTOMOVE_OFF);
			client.saveUserSettings(false);
		}
		if (source == fAutomoveOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_AUTOMOVE, IClientPropertyValue.SETTING_AUTOMOVE_ON);
			client.saveUserSettings(false);
		}
		if (source == fBlitzPanelOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_BLITZ_TARGET_PANEL, IClientPropertyValue.SETTING_BLITZ_TARGET_PANEL_OFF);
			client.saveUserSettings(false);
		}
		if (source == fBlitzPanelOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_BLITZ_TARGET_PANEL, IClientPropertyValue.SETTING_BLITZ_TARGET_PANEL_ON);
			client.saveUserSettings(false);
		}
		if (source == gazePanelOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_GAZE_TARGET_PANEL, IClientPropertyValue.SETTING_GAZE_TARGET_PANEL_ON);
			client.saveUserSettings(false);
		}
		if (source == gazePanelOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_GAZE_TARGET_PANEL, IClientPropertyValue.SETTING_GAZE_TARGET_PANEL_OFF);
			client.saveUserSettings(false);
		}
		if (source == rightClickEndActionOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_RIGHT_CLICK_END_ACTION, IClientPropertyValue.SETTING_RIGHT_CLICK_END_ACTION_ON);
			client.saveUserSettings(false);
		}
		if (source == rightClickLegacyModeItem) {
			client.setProperty(CommonProperty.SETTING_RIGHT_CLICK_END_ACTION, IClientPropertyValue.SETTING_RIGHT_CLICK_LEGACY_MODE);
			client.saveUserSettings(false);
		}
		if (source == rightClickOpensContextMenuItem) {
			client.setProperty(CommonProperty.SETTING_RIGHT_CLICK_END_ACTION, IClientPropertyValue.SETTING_RIGHT_CLICK_OPENS_CONTEXT_MENU);
			client.saveUserSettings(false);
		}
		if (source == rightClickEndActionOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_RIGHT_CLICK_END_ACTION, IClientPropertyValue.SETTING_RIGHT_CLICK_END_ACTION_OFF);
			client.saveUserSettings(false);
		}
		if (source == fRangeGridAlwaysOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_RANGEGRID, IClientPropertyValue.SETTING_RANGEGRID_ALWAYS_ON);
			client.saveUserSettings(false);
		}

		if (source == fRangeGridToggleMenuItem) {
			client.setProperty(CommonProperty.SETTING_RANGEGRID, IClientPropertyValue.SETTING_RANGEGRID_TOGGLE);
			client.saveUserSettings(false);
		}

		if (source == markUsedPlayersCheckIconGreenMenuItem) {
			client.setProperty(CommonProperty.SETTING_MARK_USED_PLAYERS, IClientPropertyValue.SETTING_MARK_USED_PLAYERS_CHECK_ICON_GREEN);
			client.saveUserSettings(true);
		}

		if (source == markUsedPlayersDefaultMenuItem) {
			client.setProperty(CommonProperty.SETTING_MARK_USED_PLAYERS, IClientPropertyValue.SETTING_MARK_USED_PLAYERS_DEFAULT);
			client.saveUserSettings(true);
		}

		if (source == markBlitzingPlayerOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_MARK_BLITZING_PLAYER, IClientPropertyValue.SETTING_MARK_BLITZING_PLAYER_ON);
			client.saveUserSettings(true);
		}

		if (source == markBlitzingPlayerOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_MARK_BLITZING_PLAYER, IClientPropertyValue.SETTING_MARK_BLITZING_PLAYER_OFF);
			client.saveUserSettings(true);
		}

		if (source == markActingPlayerActionOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_MARK_ACTING_PLAYER_ACTION, IClientPropertyValue.SETTING_MARK_ACTING_PLAYER_ACTION_ON);
			client.saveUserSettings(true);
		}

		if (source == markActingPlayerActionOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_MARK_ACTING_PLAYER_ACTION, IClientPropertyValue.SETTING_MARK_ACTING_PLAYER_ACTION_OFF);
			client.saveUserSettings(true);
		}

		// Tacklezones Player Mode Menu Item Handlers
		if (source == tzPlayerNoneMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE, IClientPropertyValue.SETTING_TACKLEZONES_NONE);
			client.saveUserSettings(true);
		}
		if (source == tzPlayerHomeMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE, IClientPropertyValue.SETTING_TACKLEZONES_HOME);
			client.saveUserSettings(true);
		}
		if (source == tzPlayerAwayMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE, IClientPropertyValue.SETTING_TACKLEZONES_AWAY);
			client.saveUserSettings(true);
		}
		if (source == tzPlayerBothMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE, IClientPropertyValue.SETTING_TACKLEZONES_BOTH);
			client.saveUserSettings(true);
		}
		if (source == tzPlayerPassiveMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE, IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE);
			client.saveUserSettings(true);
		}
		if (source == tzPlayerPassiveBothOnSetupMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_PLAYER_MODE, IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE_BOTH_ON_SETUP);
			client.saveUserSettings(true);
		}

		// Tacklezones Spectator Mode Menu Item Handlers
		if (source == tzSpectatorNoneMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE, IClientPropertyValue.SETTING_TACKLEZONES_NONE);
			client.saveUserSettings(true);
		}
		if (source == tzSpectatorHomeMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE, IClientPropertyValue.SETTING_TACKLEZONES_HOME);
			client.saveUserSettings(true);
		}
		if (source == tzSpectatorAwayMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE, IClientPropertyValue.SETTING_TACKLEZONES_AWAY);
			client.saveUserSettings(true);
		}
		if (source == tzSpectatorBothMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE, IClientPropertyValue.SETTING_TACKLEZONES_BOTH);
			client.saveUserSettings(true);
		}
		if (source == tzSpectatorPassiveMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE, IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE);
			client.saveUserSettings(true);
		}
		if (source == tzSpectatorPassiveBothOnSetupMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_SPECTATOR_MODE, IClientPropertyValue.SETTING_TACKLEZONES_PASSIVE_BOTH_ON_SETUP);
			client.saveUserSettings(true);
		}

		if (source == tzOverlapOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_OVERLAP, IClientPropertyValue.SETTING_TACKLEZONES_OVERLAP_ON);
			client.saveUserSettings(true);
		}

		if (source == tzOverlapOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_OVERLAP, IClientPropertyValue.SETTING_TACKLEZONES_OVERLAP_OFF);
			client.saveUserSettings(true);
		}

		if (source == tzContourOnMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_CONTOUR, IClientPropertyValue.SETTING_TACKLEZONES_CONTOUR_ON);
			client.saveUserSettings(true);
		}

		if (source == tzContourOffMenuItem) {
			client.setProperty(CommonProperty.SETTING_TACKLEZONES_CONTOUR, IClientPropertyValue.SETTING_TACKLEZONES_CONTOUR_OFF);
			client.saveUserSettings(true);
		}
	}

	private void createMarkUsedPlayerMenu() {
		JMenu markUsedPlayersMenu = new JMenu(dimensionProvider, SETTING_MARK_USED_PLAYERS);
		markUsedPlayersMenu.setMnemonic(KeyEvent.VK_M);
		add(markUsedPlayersMenu);

		ButtonGroup markUsedPlayersGroup = new ButtonGroup();

		markUsedPlayersDefaultMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Fade only");
		markUsedPlayersDefaultMenuItem.addActionListener(this);
		markUsedPlayersGroup.add(markUsedPlayersDefaultMenuItem);
		markUsedPlayersMenu.add(markUsedPlayersDefaultMenuItem);

		markUsedPlayersCheckIconGreenMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Green check mark");
		markUsedPlayersCheckIconGreenMenuItem.addActionListener(this);
		markUsedPlayersGroup.add(markUsedPlayersCheckIconGreenMenuItem);
		markUsedPlayersMenu.add(markUsedPlayersCheckIconGreenMenuItem);
	}

	private void createMarkBlitzingPlayerMenu() {
		JMenu markBlitzingPlayerMenu = new JMenu(dimensionProvider, SETTING_MARK_BLITZING_PLAYER);
		markBlitzingPlayerMenu.setMnemonic(KeyEvent.VK_B);
		add(markBlitzingPlayerMenu);

		ButtonGroup markBlitzingPlayerGroup = new ButtonGroup();

		markBlitzingPlayerOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Enable");
		markBlitzingPlayerOnMenuItem.addActionListener(this);
		markBlitzingPlayerGroup.add(markBlitzingPlayerOnMenuItem);
		markBlitzingPlayerMenu.add(markBlitzingPlayerOnMenuItem);

		markBlitzingPlayerOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Disable");
		markBlitzingPlayerOffMenuItem.addActionListener(this);
		markBlitzingPlayerGroup.add(markBlitzingPlayerOffMenuItem);
		markBlitzingPlayerMenu.add(markBlitzingPlayerOffMenuItem);
	}

	private void createMarkActingPlayerActionMenu() {
		JMenu markActingPlayerActionMenu = new JMenu(dimensionProvider, SETTING_MARK_ACTING_PLAYER_ACTION);
		markActingPlayerActionMenu.setMnemonic(KeyEvent.VK_A);
		add(markActingPlayerActionMenu);

		ButtonGroup markActingPlayerActionGroup = new ButtonGroup();

		markActingPlayerActionOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Enable");
		markActingPlayerActionOnMenuItem.addActionListener(this);
		markActingPlayerActionGroup.add(markActingPlayerActionOnMenuItem);
		markActingPlayerActionMenu.add(markActingPlayerActionOnMenuItem);

		markActingPlayerActionOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Disable");
		markActingPlayerActionOffMenuItem.addActionListener(this);
		markActingPlayerActionGroup.add(markActingPlayerActionOffMenuItem);
		markActingPlayerActionMenu.add(markActingPlayerActionOffMenuItem);
	}

	private void createRangegridMenu() {
		JMenu fRangeGridMenu = new JMenu(dimensionProvider, SETTING_RANGEGRID);
		fRangeGridMenu.setMnemonic(KeyEvent.VK_R);
		add(fRangeGridMenu);

		ButtonGroup rangeGridGroup = new ButtonGroup();

		fRangeGridAlwaysOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Range Grid always on");
		fRangeGridAlwaysOnMenuItem.addActionListener(this);
		rangeGridGroup.add(fRangeGridAlwaysOnMenuItem);
		fRangeGridMenu.add(fRangeGridAlwaysOnMenuItem);

		fRangeGridToggleMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Range Grid toggle");
		fRangeGridToggleMenuItem.addActionListener(this);
		rangeGridGroup.add(fRangeGridToggleMenuItem);
		fRangeGridMenu.add(fRangeGridToggleMenuItem);
	}

	private void createBallAndChainMenu() {
		ButtonGroup reRollBallAndChainPanelGroup = new ButtonGroup();
		reRollBallAndChainPanelMenu = new JMenu(dimensionProvider, menuTitles.get(SETTING_RE_ROLL_BALL_AND_CHAIN));
		for (Map.Entry<String, String> entry : menuEntries.get(SETTING_RE_ROLL_BALL_AND_CHAIN).entrySet()) {
			JRadioButtonMenuItem item = new JRadioButtonMenuItem(dimensionProvider, entry.getValue());
			item.setName(entry.getKey());
			item.addActionListener(this);
			reRollBallAndChainPanelGroup.add(item);
			reRollBallAndChainPanelMenu.add(item);
			if (IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_ALWAYS.equals(entry.getKey())) {
				reRollBallAndChainAlwaysMenuItem = item;
			} else if (IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NO_OPPONENT.equals(entry.getKey())) {
				reRollBallAndChainNoOpponentMenuItem = item;
			} else if (IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_TEAM_MATE.equals(entry.getKey())) {
				reRollBallAndChainTeamMateMenuItem = item;
			} else if (IClientPropertyValue.SETTING_RE_ROLL_BALL_AND_CHAIN_NEVER.equals(entry.getKey())) {
				reRollBallAndChainNeverMenuItem = item;
			}
		}
		add(reRollBallAndChainPanelMenu);
	}

	private void createSkillSettingsMenu() {
		skillSettingsMenuItem = new JMenuItem(dimensionProvider, "Skill settings");
		skillSettingsMenuItem.addActionListener(this);
		add(skillSettingsMenuItem);
	}

	public void showSkillSettingsDialog(boolean required) {
		Map<CommonProperty, Map<String, String>> settingEntries = new LinkedHashMap<>();
		for (CommonProperty property : DialogSkillSettings.SETTING_PROPERTIES) {
			settingEntries.put(property, getMenuEntries(property));
		}
		showDialog(new DialogSkillSettings(client, settingEntries, required));
	}

	@Override
	public void dialogClosed(IDialog dialog) {
		super.dialogClosed(dialog);
		if (dialog instanceof DialogSkillSettings) {
			DialogSkillSettings skillSettings = (DialogSkillSettings) dialog;
			if (skillSettings.isSaved()) {
				for (CommonProperty property : DialogSkillSettings.SETTING_PROPERTIES) {
					String setting = skillSettings.getSetting(property);
					if (setting != null) {
						client.setProperty(property, setting);
					}
				}
				client.saveUserSettings(false);
			}
		}
	}

	private void createRightClickMenu() {
		ButtonGroup rightClickEndActionPanelGroup = new ButtonGroup();
		JMenu rightClickEndActionPanelMenu = new JMenu(dimensionProvider, SETTING_RIGHT_CLICK_END_ACTION);
		rightClickEndActionPanelMenu.setMnemonic(KeyEvent.VK_R);
		add(rightClickEndActionPanelMenu);

		rightClickEndActionOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Ends Action/Selection");
		rightClickEndActionOnMenuItem.addActionListener(this);
		rightClickEndActionPanelGroup.add(rightClickEndActionOnMenuItem);
		rightClickEndActionPanelMenu.add(rightClickEndActionOnMenuItem);

		rightClickLegacyModeItem = new JRadioButtonMenuItem(dimensionProvider, "Works like Left Click (Legacy)");
		rightClickLegacyModeItem.addActionListener(this);
		rightClickEndActionPanelGroup.add(rightClickLegacyModeItem);
		rightClickEndActionPanelMenu.add(rightClickLegacyModeItem);

		rightClickOpensContextMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Selects Player/Opens Context Menu");
		rightClickOpensContextMenuItem.addActionListener(this);
		rightClickEndActionPanelGroup.add(rightClickOpensContextMenuItem);
		rightClickEndActionPanelMenu.add(rightClickOpensContextMenuItem);

		rightClickEndActionOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Disabled");
		rightClickEndActionOffMenuItem.addActionListener(this);
		rightClickEndActionPanelGroup.add(rightClickEndActionOffMenuItem);
		rightClickEndActionPanelMenu.add(rightClickEndActionOffMenuItem);
	}

	private void createGazePanelMenu() {
		ButtonGroup gazeTargetPanelGroup = new ButtonGroup();
		JMenu gazeTargetPanelMenu = new JMenu(dimensionProvider, SETTING_GAZE_TARGET_PANEL);
		gazeTargetPanelMenu.setMnemonic(KeyEvent.VK_G);
		add(gazeTargetPanelMenu);

		gazePanelOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Enable");
		gazePanelOnMenuItem.addActionListener(this);
		gazeTargetPanelGroup.add(gazePanelOnMenuItem);
		gazeTargetPanelMenu.add(gazePanelOnMenuItem);

		gazePanelOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Disable");
		gazePanelOffMenuItem.addActionListener(this);
		gazeTargetPanelGroup.add(gazePanelOffMenuItem);
		gazeTargetPanelMenu.add(gazePanelOffMenuItem);
	}

	private void createBlitzPanelMenu() {
		ButtonGroup blitzTargetPanelGroup = new ButtonGroup();
		JMenu blitzTargetPanelMenu = new JMenu(dimensionProvider, SETTING_BLITZ_TARGET_PANEL);
		blitzTargetPanelMenu.setMnemonic(KeyEvent.VK_B);
		add(blitzTargetPanelMenu);

		fBlitzPanelOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Enable");
		fBlitzPanelOnMenuItem.addActionListener(this);
		blitzTargetPanelGroup.add(fBlitzPanelOnMenuItem);
		blitzTargetPanelMenu.add(fBlitzPanelOnMenuItem);

		fBlitzPanelOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Disable");
		fBlitzPanelOffMenuItem.addActionListener(this);
		blitzTargetPanelGroup.add(fBlitzPanelOffMenuItem);
		blitzTargetPanelMenu.add(fBlitzPanelOffMenuItem);
	}

	private void createAutomoveMenu() {
		JMenu fAutomoveMenu = new JMenu(dimensionProvider, SETTING_AUTOMOVE);
		fAutomoveMenu.setMnemonic(KeyEvent.VK_A);
		add(fAutomoveMenu);

		ButtonGroup automoveGroup = new ButtonGroup();

		fAutomoveOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Enable");
		fAutomoveOnMenuItem.addActionListener(this);
		automoveGroup.add(fAutomoveOnMenuItem);
		fAutomoveMenu.add(fAutomoveOnMenuItem);

		fAutomoveOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Disable");
		fAutomoveOffMenuItem.addActionListener(this);
		automoveGroup.add(fAutomoveOffMenuItem);
		fAutomoveMenu.add(fAutomoveOffMenuItem);
	}

	private void createTacklezonesMenu() {
		JMenu tacklezonesMenu = new JMenu(dimensionProvider, "Tacklezones");
		tacklezonesMenu.setMnemonic(KeyEvent.VK_T);
		if (UtilGameOption.isOptionEnabled(client.getGame(), GameOptionId.ENABLE_TACKLEZONE_OVERLAYS)
			|| client.getMode() != ClientMode.PLAYER) {
			add(tacklezonesMenu);
		}

		// --- Player Mode ---
		JMenu playerModeMenu = new JMenu(dimensionProvider, "Player Mode");
		playerModeMenu.setMnemonic(KeyEvent.VK_P);
		tacklezonesMenu.add(playerModeMenu);

		ButtonGroup playerModeGroup = new ButtonGroup();

		tzPlayerNoneMenuItem = new JRadioButtonMenuItem(dimensionProvider, "None");
		tzPlayerNoneMenuItem.setMnemonic(KeyEvent.VK_N);
		tzPlayerNoneMenuItem.addActionListener(this);
		playerModeGroup.add(tzPlayerNoneMenuItem);
		playerModeMenu.add(tzPlayerNoneMenuItem);

		tzPlayerHomeMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Home");
		tzPlayerHomeMenuItem.setMnemonic(KeyEvent.VK_H);
		tzPlayerHomeMenuItem.addActionListener(this);
		playerModeGroup.add(tzPlayerHomeMenuItem);
		playerModeMenu.add(tzPlayerHomeMenuItem);

		tzPlayerAwayMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Away");
		tzPlayerAwayMenuItem.setMnemonic(KeyEvent.VK_A);
		tzPlayerAwayMenuItem.addActionListener(this);
		playerModeGroup.add(tzPlayerAwayMenuItem);
		playerModeMenu.add(tzPlayerAwayMenuItem);

		tzPlayerBothMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Both");
		tzPlayerBothMenuItem.setMnemonic(KeyEvent.VK_B);
		tzPlayerBothMenuItem.addActionListener(this);
		playerModeGroup.add(tzPlayerBothMenuItem);
		playerModeMenu.add(tzPlayerBothMenuItem);

		tzPlayerPassiveMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Passive");
		tzPlayerPassiveMenuItem.setMnemonic(KeyEvent.VK_P);
		tzPlayerPassiveMenuItem.addActionListener(this);
		playerModeGroup.add(tzPlayerPassiveMenuItem);
		playerModeMenu.add(tzPlayerPassiveMenuItem);

		tzPlayerPassiveBothOnSetupMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Passive (both on setup)");
		tzPlayerPassiveBothOnSetupMenuItem.setMnemonic(KeyEvent.VK_S);
		tzPlayerPassiveBothOnSetupMenuItem.addActionListener(this);
		playerModeGroup.add(tzPlayerPassiveBothOnSetupMenuItem);
		playerModeMenu.add(tzPlayerPassiveBothOnSetupMenuItem);

		// --- Spectator Mode ---
		JMenu spectatorModeMenu = new JMenu(dimensionProvider, "Spectator Mode");
		spectatorModeMenu.setMnemonic(KeyEvent.VK_S);
		tacklezonesMenu.add(spectatorModeMenu);

		ButtonGroup spectatorModeGroup = new ButtonGroup();

		tzSpectatorNoneMenuItem = new JRadioButtonMenuItem(dimensionProvider, "None");
		tzSpectatorNoneMenuItem.setMnemonic(KeyEvent.VK_N);
		tzSpectatorNoneMenuItem.addActionListener(this);
		spectatorModeGroup.add(tzSpectatorNoneMenuItem);
		spectatorModeMenu.add(tzSpectatorNoneMenuItem);

		tzSpectatorHomeMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Home");
		tzSpectatorHomeMenuItem.setMnemonic(KeyEvent.VK_H);
		tzSpectatorHomeMenuItem.addActionListener(this);
		spectatorModeGroup.add(tzSpectatorHomeMenuItem);
		spectatorModeMenu.add(tzSpectatorHomeMenuItem);

		tzSpectatorAwayMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Away");
		tzSpectatorAwayMenuItem.setMnemonic(KeyEvent.VK_A);
		tzSpectatorAwayMenuItem.addActionListener(this);
		spectatorModeGroup.add(tzSpectatorAwayMenuItem);
		spectatorModeMenu.add(tzSpectatorAwayMenuItem);

		tzSpectatorBothMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Both");
		tzSpectatorBothMenuItem.setMnemonic(KeyEvent.VK_B);
		tzSpectatorBothMenuItem.addActionListener(this);
		spectatorModeGroup.add(tzSpectatorBothMenuItem);
		spectatorModeMenu.add(tzSpectatorBothMenuItem);

		tzSpectatorPassiveMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Passive");
		tzSpectatorPassiveMenuItem.setMnemonic(KeyEvent.VK_P);
		tzSpectatorPassiveMenuItem.addActionListener(this);
		spectatorModeGroup.add(tzSpectatorPassiveMenuItem);
		spectatorModeMenu.add(tzSpectatorPassiveMenuItem);

		tzSpectatorPassiveBothOnSetupMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Passive (both on setup)");
		tzSpectatorPassiveBothOnSetupMenuItem.setMnemonic(KeyEvent.VK_S);
		tzSpectatorPassiveBothOnSetupMenuItem.addActionListener(this);
		spectatorModeGroup.add(tzSpectatorPassiveBothOnSetupMenuItem);
		spectatorModeMenu.add(tzSpectatorPassiveBothOnSetupMenuItem);

		tacklezonesMenu.addSeparator();

		// --- No Overlap (global) ---
		JMenu tzNoOverlapMenu = new JMenu(dimensionProvider, "Overlap");
		tzNoOverlapMenu.setMnemonic(KeyEvent.VK_V);
		tacklezonesMenu.add(tzNoOverlapMenu);

		ButtonGroup noOverlapGroup = new ButtonGroup();

		tzOverlapOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Off");
		tzOverlapOffMenuItem.setMnemonic(KeyEvent.VK_F);
		tzOverlapOffMenuItem.addActionListener(this);
		noOverlapGroup.add(tzOverlapOffMenuItem);
		tzNoOverlapMenu.add(tzOverlapOffMenuItem);

		tzOverlapOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "On");
		tzOverlapOnMenuItem.setMnemonic(KeyEvent.VK_N);
		tzOverlapOnMenuItem.addActionListener(this);
		noOverlapGroup.add(tzOverlapOnMenuItem);
		tzNoOverlapMenu.add(tzOverlapOnMenuItem);

		// --- Contour (global) ---
		JMenu tzContourMenu = new JMenu(dimensionProvider, "Contour");
		tzContourMenu.setMnemonic(KeyEvent.VK_C);
		tacklezonesMenu.add(tzContourMenu);

		ButtonGroup contourGroup = new ButtonGroup();

		tzContourOffMenuItem = new JRadioButtonMenuItem(dimensionProvider, "Off");
		tzContourOffMenuItem.setMnemonic(KeyEvent.VK_F);
		tzContourOffMenuItem.addActionListener(this);
		contourGroup.add(tzContourOffMenuItem);
		tzContourMenu.add(tzContourOffMenuItem);

		tzContourOnMenuItem = new JRadioButtonMenuItem(dimensionProvider, "On");
		tzContourOnMenuItem.setMnemonic(KeyEvent.VK_N);
		tzContourOnMenuItem.addActionListener(this);
		contourGroup.add(tzContourOnMenuItem);
		tzContourMenu.add(tzContourOnMenuItem);
	}

	public String menuName(CommonProperty menuProperty) {
		return menuTitles.getOrDefault(menuProperty, "");
	}

	public Map<String, String> menuEntries(CommonProperty menuProperty) {
		return getMenuEntries(menuProperty);
	}

	private Map<String, String> getMenuEntries(CommonProperty menuProperty) {
		if ((SETTING_DODGE_BLOCK.equals(menuProperty) || DialogSkillSettings.MODIFIER_SETTING_PROPERTIES.contains(menuProperty))
			&& client.getGame().getOptions().getRulesVersion() != RulesCollection.Rules.BB2025) {
			return new LinkedHashMap<>();
		}
		Map<String, String> entries = menuEntries.get(menuProperty);
		return entries != null ? new LinkedHashMap<>(entries) : new LinkedHashMap<>();
	}
}
