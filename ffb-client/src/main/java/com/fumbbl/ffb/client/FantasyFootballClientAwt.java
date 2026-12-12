package com.fumbbl.ffb.client;

import com.fumbbl.ffb.ClientStateId;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FantasyFootballException;
import com.fumbbl.ffb.IClientProperty;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.client.dialog.DialogAboutHandler;
import com.fumbbl.ffb.client.dialog.IDialog;
import com.fumbbl.ffb.client.overlay.Overlay;
import com.fumbbl.ffb.client.overlay.PathSketchOverlay;
import com.fumbbl.ffb.client.sound.SoundEngine;
import com.fumbbl.ffb.client.state.ClientStateAwt;
import com.fumbbl.ffb.client.state.ClientStateFactoryAwt;
import com.fumbbl.ffb.client.state.logic.LogicModule;
import com.fumbbl.ffb.client.util.UiDispatcher;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.util.StringTool;

import javax.swing.UIManager;
import java.awt.Insets;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

/**
 * @author Kalimar
 */
public class FantasyFootballClientAwt extends FantasyFootballClient {
	private UserInterface fUserInterface;
	private Properties fProperties;
	private ActionKeyBindings fActionKeyBindings;
	private ClientReplayer fReplayer;
	private final ClientLogger logger;
	private Overlay activeOverlay;
	private PathSketchOverlay pathSketchOverlay;

	private final UiDispatcher uiDispatcher = new UiDispatcher();

	private transient int currentMouseButton;

	private Preferences prefs;

	public FantasyFootballClientAwt(ClientParameters pParameters) throws IOException {
		super(pParameters);
		logger = new ClientLogger(getLogFolder(), logEnabled(), gameId());

		// loading the icon definitions and initializing sound do not touch Swing components, doing them on the calling
		// thread keeps the event dispatch thread responsive during startup
		IconCache iconCache = new IconCache(this);
		iconCache.init();
		SoundEngine soundEngine = new SoundEngine(this);
		soundEngine.init();

		uiDispatcher.runOnUiThreadAndWait(() -> createUserInterface(iconCache, soundEngine));
	}

	private void createUserInterface(IconCache iconCache, SoundEngine soundEngine) {
		fActionKeyBindings = new ActionKeyBindings(this);

		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
			UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
			UIManager.put("InternalFrame.useTaskBar", Boolean.FALSE);
		} catch (Exception e) {
			logWithOutGameId(e);
		}

		fReplayer = new ClientReplayer(this);

		fUserInterface = new UserInterface(this, iconCache, soundEngine);
		fUserInterface.applyClientLayout();
		fUserInterface.getGameMenuBar().refresh();

		fUserInterface.getDialogManager().setShownDialogParameter(null);
		fUserInterface.getDialogManager().updateDialog();
		fUserInterface.getChat().requestChatInputFocus();

		setClientStateFactory();

		pathSketchOverlay = new PathSketchOverlay(this);
	}

	@Override
	protected void setClientStateFactory() {
		fStateFactory = new ClientStateFactoryAwt(this);
	}

	public UserInterface getUserInterface() {
		return fUserInterface;
	}

	public void showUserInterface() {
		uiDispatcher.runOnUiThreadAndWait(() -> {
			getUserInterface().getFieldComponent().getLayerField().drawWeather(Weather.INTRO);
			getUserInterface().getFieldComponent().refresh();
			getUserInterface().setVisible(true);

			DialogAboutHandler aboutDialogHandler = new DialogAboutHandler(this);
			aboutDialogHandler.showDialog();
		});

		// connecting to the server and loading the game or replay must not happen on the event dispatch thread,
		// otherwise the user interface freezes during startup
		Thread startupThread = new Thread(() -> {
			try {
				startClient();
			} catch (Exception all) {
				logWithOutGameId(all);
			}
		}, "FFB-Client-Startup");
		startupThread.start();
	}

	public void dialogClosed(IDialog pDialog) {
		pDialog.hideDialog();
	}

	public void exit() {
		getUserInterface().setVisible(false);
		System.exit(0);
	}

	public String getProperty(CommonProperty property) {
		return getProperty(property.getKey());
	}

	public String getProperty(String pProperty) {
		return fProperties.getProperty(pProperty);
	}

	public void setProperty(CommonProperty pProperty, String pValue) {
		setProperty(pProperty.getKey(), pValue);
		if (logger != null) {
			if (pProperty == CommonProperty.SETTING_LOG_DIR) {
				logger.updateLogPath(pValue);
			}
			if (pProperty == CommonProperty.SETTING_SOUND_MODE) {
				logger.updateEnabled(logEnabled());
			}
		}
	}

	public void setProperty(String pProperty, String pValue) {
		if ((fProperties == null) || (pProperty == null) || (pValue == null)) {
			return;
		}
		fProperties.setProperty(pProperty, pValue);
	}

	protected void initUI() {
		getUserInterface().init(getGame().getOptions());
	}

	protected void clearPrefs() {
		try {
			prefs.clear();
		} catch (BackingStoreException e) {
			logError(0, "Could not clear locally stored properties: " + e.getMessage());
		}
	}

	protected void setPref(String key, String value) {
		prefs.put(key, value);
	}

	public static void main(String[] args) {

		try {
			ClientParameters parameters = ClientParameters.createValidParams(args);
			if (parameters == null) {
				System.out.println(ClientParameters.USAGE);
				return;
			}
			// only the user interface is created on the event dispatch thread, everything else is set up on this thread.
			// Blocking the event dispatch thread for seconds during startup can hang the client under OpenWebStart, when
			// focus events of its own windows (e.g. the Java console) pile up behind the blocked event dispatch thread
			FantasyFootballClientAwt client = new FantasyFootballClientAwt(parameters);
			client.showUserInterface();
		} catch (Exception all) {
			all.printStackTrace(System.err);
		}

	}

	public ActionKeyBindings getActionKeyBindings() {
		return fActionKeyBindings;
	}

	public ClientReplayer getReplayer() {
		return fReplayer;
	}

	public void loadProperties() throws IOException {
		fProperties = new Properties();
		try (InputStream propertyInputStream = getClass().getResourceAsStream("/client.ini")) {
			fProperties.load(propertyInputStream);
		}
	}

	public List<CommonProperty> getLocallyStoredPropertyKeys() {
		String property = getProperty(CommonProperty.SETTING_LOCAL_SETTINGS);
		if (!StringTool.isProvided(property)) {
			return Collections.emptyList();
		}

		return Arrays.stream(property.split(","))
			.map(CommonProperty::forKey)
			.filter(Objects::nonNull).collect(Collectors.toList());
	}

	public void setLocallyStoredPropertyKeys(List<CommonProperty> properties) {
		setProperty(CommonProperty.SETTING_LOCAL_SETTINGS, properties.stream().map(CommonProperty::getKey).collect(Collectors.joining(",")));
	}

	@Override
	public void loadLocallyStoredProperties(String coach) {
		try {
			prefs = Preferences.userRoot().node("FfbUserSettings_" + coach);
			Arrays.stream(prefs.keys()).map(CommonProperty::forKey)
				.filter(Objects::nonNull)
				.forEach(property -> setProperty(property, prefs.get(property.getKey(), "")));
		} catch (BackingStoreException e) {
			logDebug(0, "Could not load Preferences: " + e.getMessage());
		}
	}

	public int getServerPort() {
		if (getParameters().getPort() > 0) {
			return getParameters().getPort();
		} else {
			return Integer.parseInt(getProperty(IClientProperty.SERVER_PORT));
		}
	}

	public InetAddress getServerHost() throws UnknownHostException {
		String serverName = StringTool.isProvided(getParameters().getServer()) ? getParameters().getServer()
			: getProperty(IClientProperty.SERVER_HOST);

		return InetAddress.getByName(serverName);
	}

	@Override
	public void logError(long unused, String message) {
		logger.logError(message);
	}

	@Override
	public void logDebug(long unused, String message) {
		logger.logDebug(message);
	}

	@Override
	public void logWithOutGameId(Throwable throwable) {
		logger.log(throwable);
	}

	public int getCurrentMouseButton() {
		return currentMouseButton;
	}

	public void setCurrentMouseButton(int currentMouseButton) {
		this.currentMouseButton = currentMouseButton;
	}

	@Override
	protected void postConnect(boolean connectionEstablished) {
		getUserInterface().getStatusReport().reportConnectionEstablished(connectionEstablished);
	}

	@Override
	protected void preConnect() {
		getUserInterface().getStatusReport().reportVersion();
		try {
			getUserInterface().getStatusReport().reportConnecting(getServerHost(), getServerPort());
		} catch (UnknownHostException pUnknownHostException) {
			throw new FantasyFootballException(pUnknownHostException);
		}
	}

	@Override
	public ClientStateAwt<? extends LogicModule> getClientState() {
		return (ClientStateAwt<? extends LogicModule>) super.getClientState();
	}

	@Override
	public ClientStateAwt<? extends LogicModule> getClientState(ClientStateId id) {
		return (ClientStateAwt<? extends LogicModule>) super.getClientState(id);
	}

	private boolean logEnabled() {
		return !IClientPropertyValue.SETTING_LOG_OFF.equals(getProperty(CommonProperty.SETTING_LOG_MODE));
	}

	@Override
	public void setGame(Game pGame) {
		super.setGame(pGame);
		if (logger != null) {
			logger.updateId(pGame.getId());
		}
	}

	@Override
	public Optional<Overlay> getActiveOverlay() {
		return Optional.ofNullable(activeOverlay);
	}

	@Override
	public void setActiveOverlay(Overlay activeOverlay) {
		this.activeOverlay = activeOverlay;
	}

	@Override
	public void replayInitialized() {
		setActiveOverlay(pathSketchOverlay);
	}

	@Override
	public List<Overlay> getOverlays() {
		return Collections.singletonList(pathSketchOverlay);
	}

	@Override
	public void initRulesDependentMembers() {
		fStateFactory.registerStatesForRules();
	}
}
