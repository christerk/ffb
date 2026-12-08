package com.fumbbl.ffb.client.ui.menu;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.ClientStateId;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.dialog.IDialog;
import com.fumbbl.ffb.client.dialog.IDialogCloseListener;
import com.fumbbl.ffb.client.overlay.sketch.ClientSketchManager;
import com.fumbbl.ffb.client.ui.menu.game.GameModeMenu;
import com.fumbbl.ffb.client.ui.menu.game.ReplayMenu;
import com.fumbbl.ffb.client.ui.menu.game.StandardGameMenu;
import com.fumbbl.ffb.client.ui.menu.settings.UserSettingsMenu;
import com.fumbbl.ffb.client.ui.strategies.click.ClickStrategyRegistry;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * @author Kalimar
 */
public class GameMenuBar extends JMenuBar implements ActionListener, IDialogCloseListener {

	private final FantasyFootballClient fClient;
	private GameModeMenu gameModeMenu; // Menu for current game mode (StandardGame or Replay)

	private UserSettingsMenu userSettingsMenu;
	private SetupMenu setupMenu;
	private MissingPlayersMenu missingPlayersMenu;
	private InducementsMenu inducementsMenu;

	private final StyleProvider styleProvider;
	private final UiDimensionProvider dimensionProvider;
	private final ClientSketchManager sketchManager;
	private final ClickStrategyRegistry clickStrategyRegistry;

	private final Set<FfbMenu> subMenus = new HashSet<>();

	public GameMenuBar(FantasyFootballClient client, UiDimensionProvider dimensionProvider, StyleProvider styleProvider, FontCache fontCache, ClientSketchManager sketchManager, ClickStrategyRegistry clickStrategyRegistry) {

		setFont(fontCache.font(Font.PLAIN, 12, dimensionProvider));

		fClient = client;
		this.sketchManager = sketchManager;
		this.styleProvider = styleProvider;
		this.dimensionProvider = dimensionProvider;
		this.clickStrategyRegistry = clickStrategyRegistry;

		init();

	}

	@Override
	public void remove(Component c) {
		if (c instanceof FfbMenu) {
			subMenus.remove((FfbMenu) c);
		}
		super.remove(c);
	}

	@Override
	public JMenu add(JMenu c) {
		if (c instanceof FfbMenu) {
			subMenus.add((FfbMenu) c);
		}
		return super.add(c);
	}

	public void updateJoinedCoachesMenu() {
		if (gameModeMenu instanceof ReplayMenu) {
			gameModeMenu.refresh();
		}
	}

	public void init() {

		Arrays.stream(this.getComponents()).forEach(this::remove);

		// Create and store the appropriate game mode menu
		if (getClient().getMode() == ClientMode.REPLAY) {
			gameModeMenu = new ReplayMenu(getClient(), dimensionProvider, getClient().getCommunication(), styleProvider, sketchManager, clickStrategyRegistry);
		} else {
			gameModeMenu = new StandardGameMenu(getClient(), dimensionProvider, getClient().getCommunication(), styleProvider);
		}

		add(gameModeMenu);

		setupMenu = new SetupMenu(getClient(), dimensionProvider, styleProvider);
		add(setupMenu);

		userSettingsMenu = new UserSettingsMenu(getClient(), dimensionProvider, styleProvider);
		add(userSettingsMenu);

		missingPlayersMenu = new MissingPlayersMenu(getClient(), dimensionProvider, styleProvider);
		add(missingPlayersMenu);

		inducementsMenu = new InducementsMenu(getClient(), dimensionProvider, styleProvider);
		add(inducementsMenu);

		PrayersMenu prayersMenu = new PrayersMenu(getClient(), dimensionProvider, styleProvider);
		add(prayersMenu);

		OptionsMenu optionsMenu = new OptionsMenu(getClient(), dimensionProvider, styleProvider);
		add(optionsMenu);

		HelpMenu helpMenu = new HelpMenu(getClient(), dimensionProvider, styleProvider);
		add(helpMenu);

		subMenus.forEach(FfbMenu::init);

		refresh();

		// menus were replaced, so areas of the old menus not covered by the new ones have to be repainted
		revalidate();
		repaint();
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	public void refresh() {
		boolean graphicsChanged = subMenus.stream().map(FfbMenu::refresh).reduce((a, b) -> a || b).orElse(false);

		if (fClient.getUserInterface() != null && graphicsChanged) {
			fClient.getUserInterface().refreshGraphics();
		}
	}

	public boolean layoutChanged(ClientLayout layout, double scale) {
		if (layout == dimensionProvider.getLayout()
				&& scale == dimensionProvider.effectiveScale()) {
			return false;
		}

		dimensionProvider.configure(layout, scale);
		init();

		if (fClient.getClientState() != null) {
			changeState(fClient.getClientState().getId());
		}

		return true;
	}

	public void changeState(ClientStateId pStateId) {
		setupMenu.changeState(pStateId);
	}

	public void dialogClosed(IDialog pDialog) {
		fClient.getUserInterface().dialogClosed(pDialog);
	}

	public void showDialog(IDialog pDialog) {
		fClient.getUserInterface().showDialog(pDialog, this);
	}

	public void updateInducements() {
		inducementsMenu.refresh();
	}


	public void updateMissingPlayers() {
		missingPlayersMenu.refresh();
	}

	public String menuName(CommonProperty menuProperty) {
		return userSettingsMenu.menuName(menuProperty);
	}

	public Map<String, String> menuEntries(CommonProperty menuProperty) {
		return userSettingsMenu.menuEntries(menuProperty);
	}

	public void showSkillSettingsDialog(boolean required) {
		userSettingsMenu.showSkillSettingsDialog(required);
	}

	public void actionPerformed(ActionEvent e) {
		javax.swing.JMenuItem source = (javax.swing.JMenuItem) (e.getSource());
		if (source == null) {
			return;
		}

		subMenus.forEach(menu -> menu.actionPerformed(e));
	}

}
