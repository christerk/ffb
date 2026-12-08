package com.fumbbl.ffb.client;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.client.dialog.Dialog;
import com.fumbbl.ffb.client.dialog.DialogHandler;
import com.fumbbl.ffb.client.dialog.DialogInformation;
import com.fumbbl.ffb.client.dialog.DialogLeaveGame;
import com.fumbbl.ffb.client.dialog.DialogManager;
import com.fumbbl.ffb.client.dialog.IDialog;
import com.fumbbl.ffb.client.dialog.IDialogCloseListener;
import com.fumbbl.ffb.client.layout.LayoutAreas;
import com.fumbbl.ffb.client.layout.ClientLayoutPanel;
import com.fumbbl.ffb.client.layout.ClientLayoutResult;
import com.fumbbl.ffb.client.overlay.sketch.ClientSketchManager;
import com.fumbbl.ffb.client.sound.SoundEngine;
import com.fumbbl.ffb.client.ui.ChatComponent;
import com.fumbbl.ffb.client.ui.menu.GameMenuBar;
import com.fumbbl.ffb.client.ui.LogComponent;
import com.fumbbl.ffb.client.ui.LogDividerComponent;
import com.fumbbl.ffb.client.ui.ScoreBarComponent;
import com.fumbbl.ffb.client.ui.SideBarComponent;
import com.fumbbl.ffb.client.util.MarkerService;
import com.fumbbl.ffb.client.util.UiDispatcher;
import com.fumbbl.ffb.client.util.rng.MouseEntropySource;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.util.ArrayTool;
import com.fumbbl.ffb.util.StringTool;
import com.fumbbl.ffb.client.ui.strategies.click.ClickStrategyRegistry;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.util.EnumMap;

/**
 * @author Kalimar
 */
public class UserInterface extends JFrame implements WindowListener, IDialogCloseListener {

	private final FantasyFootballClient fClient;
	private IDialog currentDialog;
	private int backgroundInteractionBlockCount;
	private final FieldComponent fFieldComponent;
	private final StatusReport fStatusReport;
	private final SideBarComponent fSideBarHome;
	private final SideBarComponent fSideBarAway;
	private final IconCache fIconCache;
	private final FontCache fontCache;
	private final SoundEngine fSoundEngine;
	private final ScoreBarComponent fScoreBar;
	private final LogComponent fLog;
	private final ChatComponent fChat;
	private final DialogManager fDialogManager;
	private final JDesktopPane fDesktop;
	private GameTitle fGameTitle;
	private final PlayerIconFactory fPlayerIconFactory;
	private final MouseEntropySource fMouseEntropySource;
	private final ClickStrategyRegistry clickStrategyRegistry;

	private final UiDimensionProvider uiDimensionProvider;
	private final UiDimensionProvider menuDimensionProvider;
	private final PitchDimensionProvider pitchDimensionProvider;
	private final DugoutDimensionProvider dugoutDimensionProvider;
	private LayoutAreas activeLayout;
	private final StyleProvider styleProvider;
	private final CoordinateConverter coordinateConverter;
	private final ClientSketchManager sketchManager;
	private final MarkerService markerService;
	private final PitchViewport pitchViewport;
	private final ReserveBoxViewport reserveBoxViewport;
	private final SetupDragHitTester setupDragHitTester;
	private final ClientLayoutPanel layoutPanel;
	private final Timer resizeRelayoutTimer;
	private final Timer menuResizeTimer;
	private final WindowSizing windowSizing = new WindowSizing();
	private final UiDispatcher uiDispatcher = new UiDispatcher();
	private ClientLayout appliedLayout;
	private ClientLayoutResult layoutResult;


	/**
	 * @param iconCache   an already initialized icon cache
	 * @param soundEngine an already initialized sound engine
	 */
	public UserInterface(FantasyFootballClient pClient, IconCache iconCache, SoundEngine soundEngine) {

		markerService = new MarkerService();

		fClient = pClient;

		ClientLayout layout = preferredLayout();
		LayoutSettings settings = new LayoutSettings(layout,
				LayoutSettings.parseGuiScale(pClient.getProperty(CommonProperty.SETTING_GUI_SCALE_FACTOR)),
				new EnumMap<>(ClientLayout.class), false, false, false);
		activeLayout = LayoutAreas.forSettings(settings);
		double guiScale = settings.getGuiScale();

		uiDimensionProvider = new UiDimensionProvider(layout, guiScale);
		menuDimensionProvider = new UiDimensionProvider(layout, guiScale);
		pitchViewport = new PitchViewport(layout);
		pitchDimensionProvider = new PitchDimensionProvider(pitchViewport);
		dugoutDimensionProvider = new DugoutDimensionProvider(uiDimensionProvider);
		reserveBoxViewport = new ReserveBoxViewport(uiDimensionProvider);
		setupDragHitTester = new SetupDragHitTester(pitchViewport, reserveBoxViewport);
		coordinateConverter = new CoordinateConverter(pitchViewport);
		sketchManager = new ClientSketchManager(pClient.getParameters().getCoach(), pitchDimensionProvider, pitchViewport);

		fIconCache = iconCache;
		fontCache = new FontCache();
		fSoundEngine = soundEngine;
		UIManager.put("ToolTip.font", fontCache.font(Font.PLAIN, 14, uiDimensionProvider));
		fDialogManager = new DialogManager(getClient());
		styleProvider = new StyleProvider();
		clickStrategyRegistry = new ClickStrategyRegistry();
		setGameMenuBar(new GameMenuBar(getClient(), menuDimensionProvider, styleProvider, fontCache, sketchManager, clickStrategyRegistry));
		setGameTitle(new GameTitle());
		fPlayerIconFactory = new PlayerIconFactory();
		fStatusReport = new StatusReport(getClient());
		fMouseEntropySource = new MouseEntropySource(this);
		resizeRelayoutTimer = new Timer(100, e -> {
			applyClientLayout(false);
			persistWindowSize();
		});
		resizeRelayoutTimer.setRepeats(false);
		menuResizeTimer = new Timer(100, e -> {
			if (!isGuiScaleDialogOpen()) {
				refreshScaledMenus();
			}
		});
		menuResizeTimer.setRepeats(false);


		setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		addWindowListener(this);
		setResizable(true);

		fScoreBar = new ScoreBarComponent(getClient(), uiDimensionProvider, styleProvider, fontCache);
		LogDividerComponent logDivider = new LogDividerComponent(this::dragLogDivider);
		fFieldComponent = new FieldComponent(getClient(), pitchDimensionProvider, pitchViewport,
			fontCache, sketchManager, styleProvider);
		fLog = new LogComponent(getClient(), styleProvider, uiDimensionProvider);
		fChat = new ChatComponent(getClient(), uiDimensionProvider, styleProvider, fIconCache);
		fSideBarHome = new SideBarComponent(getClient(), true, uiDimensionProvider, dugoutDimensionProvider, styleProvider, fontCache, markerService);
		fSideBarAway = new SideBarComponent(getClient(), false, uiDimensionProvider, dugoutDimensionProvider, styleProvider, fontCache, markerService);
		layoutPanel = new ClientLayoutPanel(fFieldComponent, fSideBarHome, fSideBarAway, fScoreBar, fLog, fChat, logDivider);

		fDesktop = new JDesktopPane();
		getRootPane().addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent event) {
				menuResizeTimer.restart();
			}
		});
		fDesktop.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent event) {
				resizeRelayoutTimer.restart();
			}
		});
		fClient.getActionKeyBindings().addWindowBindings(fDesktop, this);
		fDesktop.add(layoutPanel, -1);
		getContentPane().add(fDesktop, BorderLayout.CENTER);
		fDesktop.setPreferredSize(activeLayout.defaultContentSize());
		pack();
		Dimension saved = windowSizing.restore(fClient.getProperty(CommonProperty.SETTING_WINDOW_SIZE), getSize());
		setWindowSize(saved);

		appliedLayout = activeLayout.getSettings().getLayout();
		menuResizeTimer.restart();
		// The AWT client draws the first frame after storing this window.
		applyClientLayout(true);
		fDialogManager.setShownDialogParameter(null);
		fDialogManager.updateDialog();

		getChat().requestChatInputFocus();

	}

	public void reinitializeComponents() {
		if (appliedLayout != activeLayout.getSettings().getLayout()) {
			Dimension minimumContent = activeLayout.minimumContentSize();

			windowSizing.enforceMinimumSize(this, fDesktop, minimumContent);
		}
		appliedLayout = activeLayout.getSettings().getLayout();
		menuResizeTimer.restart();
		applyClientLayout(true);

		init(null);
		boolean activeReplay = getClient().getMode() != ClientMode.REPLAY
			|| getClient().getReplayer() != null && getClient().getReplayer().hasControl();
		getChat().getReplayControl().setActive(activeReplay);
		getChat().getReplayControl().refresh();
	}

	private void configureViewports(ClientLayoutResult layoutResult) {
		String guiScale = uiDimensionProvider.cacheKey();
		String dugoutScale = dugoutDimensionProvider.cacheKey();
		String pitchScale = pitchDimensionProvider.cacheKey();

		ClientLayout layout = activeLayout.getSettings().getLayout();
		uiDimensionProvider.configure(layout, layoutResult.runtimeGuiScale());
		pitchViewport.configure(layout, layoutResult.pitchScale(), layoutResult.fieldBounds());
		reserveBoxViewport.setViewportBounds(layoutResult.homeReserveBoxBounds());

		if (!guiScale.equals(uiDimensionProvider.cacheKey())
			|| !dugoutScale.equals(dugoutDimensionProvider.cacheKey())
			|| !pitchScale.equals(pitchDimensionProvider.cacheKey())) {
			fIconCache.clear();
		}
	}

	private void applyClientLayout(boolean rebuildComponents) {
		double previousGuiScale = uiDimensionProvider.effectiveScale();
		layoutResult = activeLayout.calculate(availableClientContentSize());
		configureViewports(layoutResult);
		if (rebuildComponents || previousGuiScale != uiDimensionProvider.effectiveScale()) {
			UIManager.put("ToolTip.font", fontCache.font(Font.PLAIN, 14, uiDimensionProvider));
		}

		if (rebuildComponents) {
			fFieldComponent.initLayout();
			fLog.initLayout();
			fChat.initLayout();
			fSideBarHome.initLayout();
			fSideBarAway.initLayout();
		} else {
			fLog.resizeIfNeeded();
			fChat.resizeIfNeeded();
			fSideBarHome.resizeIfNeeded();
			fSideBarAway.resizeIfNeeded();
		}

		layoutPanel.apply(layoutResult);

		if (rebuildComponents) {
			fScoreBar.initLayout();
		} else {
			fScoreBar.resizeIfNeeded();
			fFieldComponent.resizeFieldIfNeeded();
			fFieldComponent.refreshField();
			fDesktop.revalidate();
			fDesktop.repaint();
		}

		for (JInternalFrame frame : fDesktop.getAllFrames()) {
			if (frame instanceof Dialog && frame.isVisible()) {
				((Dialog) frame).updateScale();
			}
		}
	}

	private Dimension availableClientContentSize() {
		if (fDesktop.getWidth() > 0 && fDesktop.getHeight() > 0) {
			return fDesktop.getSize();
		}
		return activeLayout.defaultContentSize();
	}

	public double getGuiScalePreference() {
		return activeLayout.getSettings().getGuiScale();
	}

	public boolean applyLayoutPreferences() {
		double guiScale = getGuiScalePreference();

		if (!isGuiScaleDialogOpen()) {
			guiScale = LayoutSettings.parseGuiScale(
					fClient.getProperty(CommonProperty.SETTING_GUI_SCALE_FACTOR));
		}

		return updateLayout(preferredLayout(), guiScale);
	}

	private boolean updateLayout(ClientLayout layout, double guiScale) {
		LayoutSettings previous = activeLayout.getSettings();
		LayoutSettings updated = previous.withLayoutAndGuiScale(layout, guiScale);

		boolean orientationChanged = previous.getLayout() != updated.getLayout();
		boolean guiChanged = previous.getGuiScale() != updated.getGuiScale();

		if (!orientationChanged && !guiChanged) {
			return false;
		}

		activeLayout = LayoutAreas.forSettings(updated);

		if (orientationChanged) {
			menuDimensionProvider.configure(layout, menuDimensionProvider.effectiveScale());
			fIconCache.clear();
			fontCache.clear();
		}

		return true;
	}

	private ClientLayout preferredLayout() {
		String orientation = fClient.getProperty(CommonProperty.SETTING_UI_LAYOUT);
		if (orientation == null) {
			return ClientLayout.LANDSCAPE;
		}
		switch (orientation) {
			case IClientPropertyValue.SETTING_LAYOUT_PORTRAIT:
				return ClientLayout.PORTRAIT;
			case IClientPropertyValue.SETTING_LAYOUT_SQUARE:
				return ClientLayout.SQUARE;
			case IClientPropertyValue.SETTING_LAYOUT_WIDE:
				return ClientLayout.WIDE;
			default:
				return ClientLayout.LANDSCAPE;
		}
	}

	public void previewGuiScale(double guiScale) {
		updateLayout(activeLayout.getSettings().getLayout(), guiScale);
		applyClientLayout(false);
	}

	private void dragLogDivider(int dividerScreenY) {
		int windowState = getExtendedState();
		boolean maximized = windowState == JFrame.MAXIMIZED_BOTH;

		if (windowState != JFrame.NORMAL && !maximized) {
			return;
		}

		Dimension content = availableClientContentSize();
		Rectangle screen = windowSizing.usableScreen(this);

		int maximumViewportWidth;

		if (maximized) {
			maximumViewportWidth = content.width;
		} else {
			maximumViewportWidth = windowSizing.maximumContentWidth(this, content, screen);
		}

		ClientLayoutResult current = activeLayout.calculate(content);

		int targetPitchHeight = dividerScreenY - layoutPanel.getLocationOnScreen().y - current.fieldBounds().y;

		LayoutAreas.DividerAdjustment adjustment = activeLayout.dividerAdjustment(current, targetPitchHeight,
				maximumViewportWidth);

		if (adjustment == null) {
			return;
		}

		activeLayout = LayoutAreas.forSettings(activeLayout.getSettings().withDividerScale(adjustment.dividerScale()));

		if (!maximized) {
			Dimension minimumContent = activeLayout.minimumContentSize();

			if (adjustment.viewportWidth() != content.width) {
				Dimension size = windowSizing.windowSizeFor(this, fDesktop,
						new Dimension(adjustment.viewportWidth(), content.height));

				windowSizing.applyWindowSize(this, fDesktop, size, screen, minimumContent);
			} else {
				windowSizing.updateMinimumSize(this, fDesktop, minimumContent);
			}
		}

		applyClientLayout(false);
	}

	public boolean isGuiScaleDialogOpen() {
		return currentDialog != null && currentDialog.getId() == DialogId.SCALING_FACTOR;
	}

	private void refreshScaledMenus() {
		// The root pane includes the menu bar, so changing menu height cannot affect its scale.
		Dimension size = getRootPane().getSize();
		if (size.width <= 0 || size.height <= 0) {
			return;
		}
		double scale = activeLayout.guiScale(size);
		if (scale == menuDimensionProvider.effectiveScale()) {
			return;
		}
		menuDimensionProvider.configure(activeLayout.getSettings().getLayout(), scale);
		getGameMenuBar().init();
		if (fClient.getClientState() != null) {
			getGameMenuBar().changeState(fClient.getClientState().getId());
		}
		refreshBackgroundInteraction();
	}

	private void refreshBackgroundInteraction() {
		if (currentDialog instanceof Dialog) {
			((Dialog) currentDialog).refreshBackgroundInteraction();
		}
	}

	void growWindow() {
		resizeWindow(windowSizing.grow(getSize()));
	}

	void shrinkWindow() {
		resizeWindow(windowSizing.shrink(getSize()));
	}

	void resetWindowSize() {
		resizeWindow(
				windowSizing.windowSizeFor(this, fDesktop, activeLayout.defaultContentSize()));
	}

	private void resizeWindow(Dimension desired) {
		setExtendedState(JFrame.NORMAL);
		setWindowSize(desired);
	}

	private void setWindowSize(Dimension desired) {
		windowSizing.setWindowSize(this, fDesktop, desired, activeLayout.minimumContentSize());
	}

	public void persistWindowSize() {
		if (isShowing() && getExtendedState() == JFrame.NORMAL) {
			String size = windowSizing.encode(getSize());
			if (!size.equals(fClient.getProperty(CommonProperty.SETTING_WINDOW_SIZE))) {
				fClient.setProperty(CommonProperty.SETTING_WINDOW_SIZE, size);
				fClient.saveUserSettings(false);
			}
		}
	}

	public ClientSketchManager getSketchManager() {
		return sketchManager;
	}

	public FontCache getFontCache() {
		return fontCache;
	}

	public StyleProvider getStyleProvider() {
		return styleProvider;
	}

	public UiDimensionProvider getUiDimensionProvider() {
		return uiDimensionProvider;
	}

	public PitchDimensionProvider getPitchDimensionProvider() {
		return pitchDimensionProvider;
	}

	public FieldComponent getFieldComponent() {
		return fFieldComponent;
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	public SideBarComponent getSideBarHome() {
		return fSideBarHome;
	}

	public SideBarComponent getSideBarAway() {
		return fSideBarAway;
	}

	public IconCache getIconCache() {
		return fIconCache;
	}

	public SoundEngine getSoundEngine() {
		return fSoundEngine;
	}

	public LogComponent getLog() {
		return fLog;
	}

	public ChatComponent getChat() {
		return fChat;
	}

	public DialogManager getDialogManager() {
		return fDialogManager;
	}

	public synchronized void beginBackgroundInteractionBlock() {
		backgroundInteractionBlockCount++;
	}

	public synchronized void endBackgroundInteractionBlock() {
		if (backgroundInteractionBlockCount > 0) {
			backgroundInteractionBlockCount--;
		}
	}

	public synchronized boolean isBackgroundInteractionBlocked() {
		return backgroundInteractionBlockCount > 0;
	}

	public MarkerService getMarkerService() {
		return markerService;
	}

	public GameTitle getGameTitle() {
		return fGameTitle;
	}

	public PitchViewport getPitchViewport() {
		return pitchViewport;
	}

	public Rectangle getLayoutBounds() {
		return layoutResult.layoutBounds();
	}

	public SetupDragHitTester getSetupDragHitTester() {
		return setupDragHitTester;
	}

	public void setGameTitle(GameTitle pGameTitle) {
		fGameTitle = pGameTitle;
		refreshTitle();
	}

	public CoordinateConverter getCoordinateConverter() {
		return coordinateConverter;
	}

	public void refreshTitle() {
		setTitle((fGameTitle != null) ? fGameTitle.toString() : "FantasyFootball");
	}

	public void refreshSideBars() {
		getSideBarHome().refresh();
		getSideBarAway().refresh();
		getScoreBar().refresh();
	}

	public void refresh() {
		refreshSideBars();
		getFieldComponent().refresh();
		getGameMenuBar().refresh();
	}

	public void init(GameOptions gameOptions) {
		uiDispatcher.runOnUiThreadAndWait(() -> initOnUiThread(gameOptions));
	}

	private void initOnUiThread(GameOptions gameOptions) {

		if (gameOptions != null && ArrayTool.isProvided(gameOptions.getOptions())) {
			getStatusReport().init(gameOptions);
		}
		getSideBarHome().init();
		getSideBarAway().init();
		getScoreBar().init();
		getFieldComponent().init();
		getGameMenuBar().init();
		refreshBackgroundInteraction();

		Game game = getClient().getGame();
		GameTitle gameTitle = new GameTitle();
		gameTitle.setClientMode(getClient().getMode());
		gameTitle.setHomeCoach(game.getTeamHome().getCoach());
		gameTitle.setAwayCoach(game.getTeamAway().getCoach());
		gameTitle.setGameTime(game.getGameTime());
		gameTitle.setTurnTime(game.getTurnTime());
		setGameTitle(gameTitle);

		String volumeSetting = getClient().getProperty(CommonProperty.SETTING_SOUND_VOLUME);
		int volume = StringTool.isProvided(volumeSetting) ? Integer.parseInt(volumeSetting) : 50;
		getClient().getUserInterface().getSoundEngine().setVolume(volume);

	}

	public JDesktopPane getDesktop() {
		return fDesktop;
	}

	public GameMenuBar getGameMenuBar() {
		return (GameMenuBar) getJMenuBar();
	}

	public void setGameMenuBar(GameMenuBar pGameMenuBar) {
		setJMenuBar(pGameMenuBar);
	}

	public ScoreBarComponent getScoreBar() {
		return fScoreBar;
	}

	public PlayerIconFactory getPlayerIconFactory() {
		return fPlayerIconFactory;
	}

	public StatusReport getStatusReport() {
		return fStatusReport;
	}

	/**
	 * @see UiDispatcher#runOnUiThreadAndWait(Runnable)
	 */
	public void invokeAndWait(Runnable pRunnable) {
		uiDispatcher.runOnUiThreadAndWait(pRunnable);
	}

	/**
	 * @see UiDispatcher#runOnUiThreadWithoutWaiting(Runnable)
	 */
	public void invokeLater(Runnable pRunnable) {
		uiDispatcher.runOnUiThreadWithoutWaiting(pRunnable);
	}

	public MouseEntropySource getMouseEntropySource() {
		return fMouseEntropySource;
	}

	public void windowClosing(WindowEvent pE) {
		DialogHandler dialogHandler = getDialogManager().getDialogHandler();
		if (dialogHandler != null && dialogHandler.preventsExit()) {
			new DialogInformation(getClient(), "Can't leave game",
				new String[]{"The game is not finished.", "You and your opponent have to close the current dialog first"},
				DialogInformation.OK_DIALOG, true).showDialog(this);
		} else {
			DialogLeaveGame leaveGameQuestion = new DialogLeaveGame(getClient());
			leaveGameQuestion.showDialog(this);
		}
	}

	public Point toClientContentPoint(java.awt.Component source, Point point) {
		return SwingUtilities.convertPoint(source, point, layoutPanel);
	}

	public void windowActivated(WindowEvent pE) {
	}

	public void windowClosed(WindowEvent pE) {
	}

	public void windowDeactivated(WindowEvent pE) {
	}

	public void windowDeiconified(WindowEvent pE) {
	}

	public void windowIconified(WindowEvent pE) {
	}

	public void windowOpened(WindowEvent pE) {
	}

	public void showDialog(IDialog dialog, IDialogCloseListener listener) {
		if (currentDialog != null) {
			currentDialog.hideDialog();
		}
		currentDialog = dialog;
		currentDialog.showDialog(listener);
	}

	public void dialogClosed(IDialog pDialog) {
		pDialog.hideDialog();
		if (currentDialog == pDialog) {
			currentDialog = null;
		}
		switch (pDialog.getId()) {
			case SCALING_FACTOR:
				refreshScaledMenus();
				break;
			case LEAVE_GAME:
				if (((DialogLeaveGame) pDialog).isChoiceYes()) {
					persistWindowSize();
					System.exit(0);
				}
				break;
			default:
				break;
		}
	}
	public void socketClosed() {
		if (getClient().getMode() == ClientMode.REPLAY) {
			if (getClient().getReplayer().isOnline()) {
				ChatComponent chat = getChat();
				chat.append(TextStyle.NONE, "The connection to the server has been closed.");
				chat.append(TextStyle.NONE, "To re-connect you need to restart the client.");
			}
		} else {
			getStatusReport().reportSocketClosed();
		}
	}

	public ClickStrategyRegistry getClickStrategyRegistry() {
		return clickStrategyRegistry;
	}
}
