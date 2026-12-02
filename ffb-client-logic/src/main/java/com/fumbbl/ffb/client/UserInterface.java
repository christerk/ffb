package com.fumbbl.ffb.client;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.client.dialog.DialogHandler;
import com.fumbbl.ffb.client.dialog.DialogInformation;
import com.fumbbl.ffb.client.dialog.DialogLeaveGame;
import com.fumbbl.ffb.client.dialog.DialogManager;
import com.fumbbl.ffb.client.dialog.IDialog;
import com.fumbbl.ffb.client.dialog.IDialogCloseListener;
import com.fumbbl.ffb.client.layout.ClientLayoutCalculator;
import com.fumbbl.ffb.client.layout.ClientLayoutPanel;
import com.fumbbl.ffb.client.layout.ClientLayoutResult;
import com.fumbbl.ffb.client.overlay.sketch.ClientSketchManager;
import com.fumbbl.ffb.client.sound.SoundEngine;
import com.fumbbl.ffb.client.state.ClientState;
import com.fumbbl.ffb.client.state.logic.LogicModule;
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

/**
 * @author Kalimar
 */
public class UserInterface extends JFrame implements WindowListener, IDialogCloseListener {

	private final FantasyFootballClient fClient;
	private IDialog currentDialog;
	private final FieldComponent fFieldComponent;
	private final StatusReport fStatusReport;
	private final SideBarComponent fSideBarHome;
	private final SideBarComponent fSideBarAway;
	private final IconCache fIconCache;
	private final FontCache fontCache;
	private final SoundEngine fSoundEngine;
	private final ScoreBarComponent fScoreBar;
	private final LogDividerComponent logDivider;
	private final LogComponent fLog;
	private final ChatComponent fChat;
	private final DialogManager fDialogManager;
	private JDesktopPane fDesktop;
	private GameTitle fGameTitle;
	private final PlayerIconFactory fPlayerIconFactory;
	private final MouseEntropySource fMouseEntropySource;
	private final ClickStrategyRegistry clickStrategyRegistry;

	private final UiDimensionProvider uiDimensionProvider;
	private final UiDimensionProvider menuDimensionProvider;
	private final PitchDimensionProvider pitchDimensionProvider;
	@SuppressWarnings("FieldCanBeLocal")
	private final DugoutDimensionProvider dugoutDimensionProvider;
	private final LayoutSettings layoutSettings;
	private final StyleProvider styleProvider;
	private final CoordinateConverter coordinateConverter;
	private final ClientSketchManager sketchManager;
	private final MarkerService markerService;
	private final PitchViewport pitchViewport;
	private final ReserveBoxViewport reserveBoxViewport;
	private final SetupDragHitTester setupDragHitTester;
	private final ClientLayoutCalculator layoutCalculator;
	private final ClientLayoutPanel layoutPanel;
	private final Timer resizeRelayoutTimer;
	private final Timer menuResizeTimer;
	private final WindowSizing windowSizing = new WindowSizing();
	private final UiDispatcher uiDispatcher = new UiDispatcher();
	private ClientLayout appliedLayout;


	public UserInterface(FantasyFootballClient pClient) {

		markerService = new MarkerService();

		fDesktop = null;
		fClient = pClient;
		layoutSettings = new LayoutSettings(pClient.getParameters().getLayout(),
			LayoutSettings.parseGuiScale(pClient.getProperty(CommonProperty.SETTING_GUI_SCALE_FACTOR)));
		uiDimensionProvider = new UiDimensionProvider(layoutSettings);
		menuDimensionProvider = new UiDimensionProvider(layoutSettings);
		pitchViewport = new PitchViewport(layoutSettings);
		pitchDimensionProvider = new PitchDimensionProvider(layoutSettings, pitchViewport);
		reserveBoxViewport = new ReserveBoxViewport(uiDimensionProvider);
		setupDragHitTester = new SetupDragHitTester(pitchViewport, reserveBoxViewport);
		coordinateConverter = new CoordinateConverter(pitchViewport);
		sketchManager = new ClientSketchManager(pClient.getParameters().getCoach(), pitchDimensionProvider, pitchViewport);
		dugoutDimensionProvider = new DugoutDimensionProvider(layoutSettings);
		fIconCache = new IconCache(getClient());
		fIconCache.init();
		fontCache = new FontCache();
		fSoundEngine = new SoundEngine(getClient());
		UIManager.put("ToolTip.font", fontCache.font(Font.PLAIN, 14, uiDimensionProvider));
		fSoundEngine.init();
		fDialogManager = new DialogManager(getClient());
		styleProvider = new StyleProvider();
		clickStrategyRegistry = new ClickStrategyRegistry();
		setGameMenuBar(new GameMenuBar(getClient(), menuDimensionProvider, styleProvider, fontCache, sketchManager, clickStrategyRegistry));
		setGameTitle(new GameTitle());
		fPlayerIconFactory = new PlayerIconFactory();
		fStatusReport = new StatusReport(getClient());
		fMouseEntropySource = new MouseEntropySource(this);
		layoutCalculator = new ClientLayoutCalculator();
		resizeRelayoutTimer = new Timer(100, e -> {
			resizeClient();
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
		logDivider = new LogDividerComponent(this::dragLogDivider);
		fFieldComponent = new FieldComponent(getClient(), uiDimensionProvider, pitchDimensionProvider, pitchViewport,
			fontCache, sketchManager, styleProvider);
		fLog = new LogComponent(getClient(), styleProvider, uiDimensionProvider);
		fChat = new ChatComponent(getClient(), uiDimensionProvider, styleProvider, fIconCache);
		fSideBarHome = new SideBarComponent(getClient(), true, uiDimensionProvider, dugoutDimensionProvider, styleProvider, fontCache, markerService);
		fSideBarAway = new SideBarComponent(getClient(), false, uiDimensionProvider, dugoutDimensionProvider, styleProvider, fontCache, markerService);
		layoutPanel = new ClientLayoutPanel(fFieldComponent, fSideBarHome, fSideBarAway, fScoreBar, fLog, fChat, logDivider);

		initComponents(false);

		getChat().requestChatInputFocus();

	}

	public void initComponents(boolean callInit) {
		boolean startup = fDesktop == null;
		if (startup) {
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
			fDesktop.setPreferredSize(layoutCalculator.defaultContentSize(layoutSettings));
			pack();
			Dimension saved = windowSizing.restore(fClient.getProperty(CommonProperty.SETTING_WINDOW_SIZE), getSize());
			setWindowSize(saved);
		} else if (appliedLayout != layoutSettings.getLayout()) {
			Dimension minimum = windowSizeFor(layoutCalculator.minimumContentSize(layoutSettings));
			if ((getWidth() < minimum.width || getHeight() < minimum.height)
				&& getExtendedState() == JFrame.NORMAL) {
				setWindowSize(getSize());
			} else {
				updateMinimumWindowSize();
			}
		}
		appliedLayout = layoutSettings.getLayout();
		menuResizeTimer.restart();
		ClientLayoutResult layoutResult = layoutCalculator.calculate(layoutSettings, availableClientContentSize());
		configureViewports(layoutResult);
		UIManager.put("ToolTip.font", fontCache.font(Font.PLAIN, 14, uiDimensionProvider));

		fFieldComponent.initLayout();
		fLog.initLayout();
		fChat.initLayout();
		fSideBarHome.initLayout();
		fSideBarAway.initLayout();
		layoutPanel.apply(layoutResult);
		fScoreBar.initLayout();

		if (callInit) {
			init(null);
			ClientState<? extends LogicModule, ? extends FantasyFootballClient> state = fClient.getClientState();
			if (state != null) {
				state.reinitializeLocalState();
			}
			boolean activeReplay = getClient().getMode() != ClientMode.REPLAY || getClient().getReplayer() != null && getClient().getReplayer().hasControl();			getChat().getReplayControl().setActive(activeReplay);
			getChat().getReplayControl().refresh();
		}
		fDialogManager.setShownDialogParameter(null);
		fDialogManager.updateDialog();
	}

	private void configureViewports(ClientLayoutResult layoutResult) {
		String guiScale = uiDimensionProvider.cacheKey();
		String dugoutScale = dugoutDimensionProvider.cacheKey();
		String pitchScale = pitchDimensionProvider.cacheKey();

		uiDimensionProvider.setRuntimeGuiScale(layoutResult.runtimeGuiScale());
		dugoutDimensionProvider.setRuntimeDugoutScale(layoutResult.runtimeDugoutScale());
		pitchViewport.setRuntimePitchScale(layoutResult.pitchScale());
		pitchViewport.setViewportBounds(layoutResult.fieldBounds());
		reserveBoxViewport.setViewportBounds(layoutResult.homeReserveBoxBounds());

		if (!guiScale.equals(uiDimensionProvider.cacheKey())
			|| !dugoutScale.equals(dugoutDimensionProvider.cacheKey())
			|| !pitchScale.equals(pitchDimensionProvider.cacheKey())) {
			fIconCache.clear();
		}
	}

	private void resizeClient() {
		double previousGuiScale = uiDimensionProvider.effectiveScale();
		ClientLayoutResult layoutResult = layoutCalculator.calculate(layoutSettings, availableClientContentSize());
		configureViewports(layoutResult);
		if (previousGuiScale != uiDimensionProvider.effectiveScale()) {
			UIManager.put("ToolTip.font", fontCache.font(Font.PLAIN, 14, uiDimensionProvider));
		}
		fLog.resizeIfNeeded();
		fChat.resizeIfNeeded();
		fSideBarHome.resizeIfNeeded();
		fSideBarAway.resizeIfNeeded();
		layoutPanel.apply(layoutResult);
		fScoreBar.resizeIfNeeded();
		fFieldComponent.resizeFieldIfNeeded();
		fFieldComponent.refreshField();
		fDesktop.revalidate();
		fDesktop.repaint();
	}

	private Dimension availableClientContentSize() {
		if (fDesktop != null && fDesktop.getWidth() > 0 && fDesktop.getHeight() > 0) {
			return fDesktop.getSize();
		}
		return layoutCalculator.defaultContentSize(layoutSettings);
	}

	public void previewGuiScale(double guiScale) {
		layoutSettings.setGuiScale(guiScale);
		resizeClient();
	}

	private void dragLogDivider(int dividerScreenY) {
		int windowState = getExtendedState();
		boolean maximized = windowState == JFrame.MAXIMIZED_BOTH;

		if (windowState != JFrame.NORMAL && !maximized) {
			return;
		}

		Dimension content = availableClientContentSize();
		Rectangle screen = usableScreen();

		int maximumViewportWidth;

		if (maximized) {
			maximumViewportWidth = content.width;
		} else {
			maximumViewportWidth = screen.width - (getWidth() - content.width);
		}

		ClientLayoutResult current = layoutCalculator.calculate(layoutSettings, content);

		int targetPitchHeight = dividerScreenY - layoutPanel.getLocationOnScreen().y
				- current.fieldBounds().y;

		ClientLayoutCalculator.DividerAdjustment adjustment = layoutCalculator.dividerAdjustment(
				layoutSettings, current, targetPitchHeight, maximumViewportWidth);

		if (adjustment == null) {
			return;
		}

		layoutSettings.setDividerScale(adjustment.dividerScale());

		if (!maximized) {
			if (adjustment.viewportWidth() != content.width) {
				Dimension size = windowSizeFor(new Dimension(adjustment.viewportWidth(), content.height));

				applyWindowSize(size, screen);
			} else {
				updateMinimumWindowSize();
			}
		}

		resizeClient();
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
		double scale = layoutCalculator.guiScale(layoutSettings, size);
		if (scale == menuDimensionProvider.effectiveScale()) {
			return;
		}
		menuDimensionProvider.setRuntimeGuiScale(scale);
		getGameMenuBar().init();
		if (fClient.getClientState() != null) {
			getGameMenuBar().changeState(fClient.getClientState().getId());
		}
	}

	void growWindow() {
		resizeWindow(windowSizing.grow(getSize()));
	}

	void shrinkWindow() {
		resizeWindow(windowSizing.shrink(getSize()));
	}

	void resetWindowSize() {
		resizeWindow(windowSizeFor(layoutCalculator.defaultContentSize(layoutSettings)));
	}

	private void resizeWindow(Dimension desired) {
		setExtendedState(JFrame.NORMAL);
		setWindowSize(desired);
	}

	private Dimension windowSizeFor(Dimension contentSize) {
		return new Dimension(contentSize.width + getWidth() - fDesktop.getWidth(),
			contentSize.height + getHeight() - fDesktop.getHeight());
	}

	private Rectangle usableScreen() {
		GraphicsConfiguration screen = getGraphicsConfiguration();
		Rectangle bounds = screen.getBounds();
		Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
		return new Rectangle(bounds.x + insets.left, bounds.y + insets.top,
			bounds.width - insets.left - insets.right, bounds.height - insets.top - insets.bottom);
	}

	private void updateMinimumWindowSize() {
		Dimension screen = usableScreen().getSize();
		Dimension minimum = windowSizeFor(layoutCalculator.minimumContentSize(layoutSettings));
		setMinimumSize(new Dimension(Math.min(getWidth(), Math.min(minimum.width, screen.width)),
			Math.min(getHeight(), Math.min(minimum.height, screen.height))));
	}

	private void setWindowSize(Dimension desired) {
		Rectangle screen = usableScreen();
		Dimension minimum = windowSizeFor(layoutCalculator.minimumContentSize(layoutSettings));

		Dimension size = windowSizing.constrain(desired, minimum, screen.getSize());

		applyWindowSize(size, screen);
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

	private void applyWindowSize(Dimension size, Rectangle screen) {
		setMinimumSize(null);

		setBounds(
				Math.max(screen.x, Math.min(getX(), screen.x + screen.width - size.width)),
				Math.max(screen.y, Math.min(getY(), screen.y + screen.height - size.height)),
				size.width, size.height);

		validate();
		updateMinimumWindowSize();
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

	public MarkerService getMarkerService() {
		return markerService;
	}

	public GameTitle getGameTitle() {
		return fGameTitle;
	}

	public PitchViewport getPitchViewport() {
		return pitchViewport;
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
		currentDialog = null;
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
