package com.fumbbl.ffb.client.state;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.FieldCoordinateBounds;
import com.fumbbl.ffb.IClientPropertyValue;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.IKeyedItem;
import com.fumbbl.ffb.client.*;
import com.fumbbl.ffb.client.state.logic.ClientAction;
import com.fumbbl.ffb.client.state.logic.Influences;
import com.fumbbl.ffb.client.state.logic.LogicModule;
import com.fumbbl.ffb.client.state.logic.interaction.ActionContext;
import com.fumbbl.ffb.client.state.logic.interaction.InteractionResult;
import com.fumbbl.ffb.client.ui.menu.GameMenuBar;
import com.fumbbl.ffb.client.ui.swing.JMenuItem;
import com.fumbbl.ffb.client.util.UtilClientCursor;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.net.INetCommandHandler;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Kalimar
 */
public abstract class ClientStateAwt<T extends LogicModule> extends ClientState<T, FantasyFootballClientAwt>
	implements INetCommandHandler, MouseListener, MouseMotionListener, ActionListener, IKeyedItem {

	private static final Set<String> ALLOW_RIGHT_CLICK_ON_PLAYER = new HashSet<String>() {{
		add(IClientPropertyValue.SETTING_RIGHT_CLICK_LEGACY_MODE);
		add(IClientPropertyValue.SETTING_RIGHT_CLICK_OPENS_CONTEXT_MENU);
	}};

	private boolean fClickable;
	private final PitchDimensionProvider pitchDimensionProvider;
	private JPopupMenu fPopupMenu;
	private int popupIndexIndex = 0;
	private final List<Integer> popupIndexes = new ArrayList<Integer>() {{
		add(0);
	}};
	private List<JPopupMenu> popupMenus;
	private final CoordinateConverter coordinateConverter;
	private final Set<FieldCoordinate> markedCoordinates = new HashSet<>();

	private Player<?> fPopupMenuPlayer;

	protected boolean menuOpen;

	public ClientStateAwt(FantasyFootballClientAwt pClient, T logicModule) {
		super(pClient, logicModule);
		setClickable(true);
		pitchDimensionProvider = pClient.getUserInterface().getPitchDimensionProvider();
		coordinateConverter = pClient.getUserInterface().getCoordinateConverter();
	}

	public void setUp() {
		super.setUp();
		UserInterface userInterface = getClient().getUserInterface();
		userInterface.getDialogManager().updateDialog();
		UtilClientCursor.setDefaultCursor(userInterface);
		menuOpen = false;
	}

	public void tearDown() {
		menuOpen = false;
		UtilClientCursor.setDefaultCursor(getClient().getUserInterface());
		super.tearDown();
	}

	// Interface Methods

	@Override
	public String getKey() {
		return logicModule.getId().name();
	}

	// MouseMotionListener
	public void mouseDragged(MouseEvent pMouseEvent) {
	}

	// MouseListener
	public void mouseClicked(MouseEvent pMouseEvent) {
	}

	// MouseListener
	public void mouseEntered(MouseEvent pMouseEvent) {
	}

	// MouseListener
	public void mousePressed(MouseEvent pMouseEvent) {
		if (getClient().getCurrentMouseButton() != MouseEvent.NOBUTTON || pMouseEvent.getID() == MouseEvent.MOUSE_WHEEL) {
			return;
		}
		getClient().setCurrentMouseButton(pMouseEvent.getButton());
	}

	// Helper Methods


	protected void drawSelectSquare() {
		drawColoredSquare(fSelectSquareCoordinate, new Color(0.0f, 0.0f, 1.0f, 0.2f));
	}

	protected void drawColoredSquare(FieldCoordinate pCoordinate, Color pColor) {
		if (pCoordinate != null) {
			FieldComponent fieldComponent = getClient().getUserInterface().getFieldComponent();

			Dimension dimension = pitchDimensionProvider.mapToLocal(pCoordinate);
			int x = dimension.width + 1;
			int y = dimension.height + 1;
			Rectangle bounds =
				new Rectangle(x, y, pitchDimensionProvider.fieldSquareSize() - 2,
					pitchDimensionProvider.fieldSquareSize() - 2);

			Graphics2D g2d = fieldComponent.getImage().createGraphics();
			g2d.setPaint(pColor);
			g2d.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
			g2d.dispose();
			fieldComponent.repaint(bounds);
		}
	}

	public void hideSelectSquare() {
		if (fSelectSquareCoordinate != null) {
			clearCoordinate(fSelectSquareCoordinate);
			super.hideSelectSquare();
		}
		clearMarkedCoordinates();
	}

	private void clearCoordinate(FieldCoordinate coordinate) {
		FieldComponent fieldComponent = getClient().getUserInterface().getFieldComponent();
		Dimension dimension = pitchDimensionProvider.mapToLocal(coordinate);
		Rectangle bounds = new Rectangle(dimension.width, dimension.height, pitchDimensionProvider.fieldSquareSize(),
			pitchDimensionProvider.fieldSquareSize());
		fieldComponent.refresh(bounds);
	}

	private void clearMarkedCoordinates() {
		markedCoordinates.forEach(this::clearCoordinate);
		markedCoordinates.clear();
	}

	public void mouseMoved(MouseEvent pMouseEvent) {
		if (isSelectable()) {
			FieldCoordinate coordinate = coordinateConverter.getFieldCoordinate(pMouseEvent);
			if ((coordinate == null) || !FieldCoordinateBounds.FIELD.isInBounds(coordinate)) {
				hideSelectSquare();
			} else {
				if (!coordinate.equals(fSelectSquareCoordinate)) {
					hideSelectSquare();
					boolean selectable;
					Optional<Player<?>> player = logicModule.getPlayer(coordinate);
					selectable = player.map(this::mouseOverPlayer).orElseGet(() -> mouseOverField(coordinate));
					if (selectable) {
						showSelectSquare(coordinate);
					}
				}
			}
		}
	}

	public void mouseExited(MouseEvent pMouseEvent) {
		hideSelectSquare();
	}

	public void mouseReleased(MouseEvent pMouseEvent) {
		getClient().setCurrentMouseButton(MouseEvent.NOBUTTON);
		FieldCoordinate coordinate = coordinateConverter.getFieldCoordinate(pMouseEvent);
		if ((getClient().getGame() != null) && (coordinate != null)) {
			Optional<Player<?>> player = logicModule.getPlayer(coordinate);
			if (pMouseEvent.isShiftDown()) {
				hideSelectSquare();
				int offsetX = 1, offsetY = 1;

				if (pitchDimensionProvider.isPitchPortrait()) {
					offsetX = -1;
				}

				Dimension dimension =
					pitchDimensionProvider.mapToLocal(coordinate.getX() + offsetX, coordinate.getY() + offsetY, false);

				if (player.isPresent()) {
					getClient().getUserInterface().getMarkerService()
						.showMarkerPopup(getClient(), getClient().getUserInterface().getFieldComponent(), player.get(),
							dimension.width, dimension.height);

				} else {
					getClient().getUserInterface().getMarkerService()
						.showMarkerPopup(getClient(), getClient().getUserInterface().getFieldComponent(), coordinate,
							dimension.width, dimension.height);
				}
			} else {
				if (isClickable()) {
					hideSelectSquare();
					String rightClickProperty = getClient().getProperty(CommonProperty.SETTING_RIGHT_CLICK_END_ACTION);
					if (logicModule.getActingPlayer().getPlayer() != null && pMouseEvent.getButton() == MouseEvent.BUTTON3 &&
						IClientPropertyValue.SETTING_RIGHT_CLICK_END_ACTION_ON.equals(rightClickProperty)) {
						if (logicModule.endPlayerActivation()) {
							getClient().getUserInterface().getFieldComponent().refresh();
						}
						menuOpen = false;
					} else if (player.isPresent() && (pMouseEvent.getButton() != MouseEvent.BUTTON3 ||
						ALLOW_RIGHT_CLICK_ON_PLAYER.contains(rightClickProperty))) {
						if (!menuOpen) {
							clickOnPlayer(player.get());
						} else {
							menuOpen = false;
						}
					} else if (pMouseEvent.getButton() != MouseEvent.BUTTON3 ||
						IClientPropertyValue.SETTING_RIGHT_CLICK_LEGACY_MODE.equals(rightClickProperty)) {
						menuOpen = false;
						clickOnField(coordinate);
					}
				}
			}
		}
	}

	public void createPopupMenus(List<List<JMenuItem>> menuItems) {
		popupMenus = menuItems.stream().map(items -> {
			JPopupMenu menu = new JPopupMenu();
			items.forEach(item -> {
				item.addActionListener(this);
				menu.add(item);
			});
			if (menuItems.size() > 1) {
				JMenuItem pager = new JMenuItem(pitchDimensionProvider, "More actions", IPlayerPopupMenuKeys.KEY_MORE_ACTION);
				pager.setAccelerator(KeyStroke.getKeyStroke(IPlayerPopupMenuKeys.KEY_MORE_ACTION, 0));
				pager.addActionListener(this);
				menu.add(pager);
			}
			return menu;
		}).collect(Collectors.toList());
		fPopupMenu = popupMenus.get(0);
	}

	public void showPopupMenuForPlayer(Player<?> pPlayer) {
		if ((pPlayer != null) && (fPopupMenu != null)) {
			fPopupMenuPlayer = pPlayer;
			FieldCoordinate coordinate = logicModule.getCoordinate(fPopupMenuPlayer);
			if (coordinate != null) {
				hideSelectSquare();
				int offsetX = 1, offsetY = 1;

				if (pitchDimensionProvider.isPitchPortrait()) {
					offsetX = -1;
				}
				Dimension dimension =
					pitchDimensionProvider.mapToLocal(coordinate.getX() + offsetX, coordinate.getY() + offsetY, false);
				fPopupMenu.show(getClient().getUserInterface().getFieldComponent(), dimension.width, dimension.height);
				menuOpen = true;
			}
		}
	}

	public void actionPerformed(ActionEvent pActionEvent) {
		JMenuItem menuItem = (JMenuItem) (pActionEvent.getSource());
		menuItemSelected(fPopupMenuPlayer, menuItem.getMnemonic());
	}

	public void clickOnField(FieldCoordinate pCoordinate) {
	}

	public void clickOnPlayer(@SuppressWarnings("unused") Player<?> pPlayer) {
	}

	public boolean mouseOverPlayer(Player<?> pPlayer) {
		if (getClient().getClientData().getSelectedPlayer() != pPlayer) {
			getClient().getClientData().setSelectedPlayer(pPlayer);
			getClient().getUserInterface().refreshSideBars();
		}
		logicModule.chompedBy(pPlayer).forEach(coordinate -> {
			drawColoredSquare(coordinate, new Color(1.0f, 0.0f, 1.0f, 0.2f));
			markedCoordinates.add(coordinate);
		});
		logicModule.chomps(pPlayer).forEach(coordinate -> {
			drawColoredSquare(coordinate,
				markedCoordinates.contains(coordinate) ? new Color(0.5f, 1.0f, 0.0f, 0.5f) : new Color(1.0f, 1.0f, 0.0f, 0.2f));
			markedCoordinates.add(coordinate);
		});
		return true;
	}

	public boolean mouseOverField(@SuppressWarnings("unused") FieldCoordinate pCoordinate) {
		resetSidebars();
		clearMarkedCoordinates();
		return true;
	}

	protected ClientStateAwt<? extends LogicModule> getDelegate(InteractionResult result) {
		return getClient().getClientState(result.getDelegate());
	}

	protected void resetSidebars() {
		if (getClient().getClientData().getSelectedPlayer() != null) {
			getClient().getClientData().setSelectedPlayer(null);
			getClient().getUserInterface().refreshSideBars();
		}
	}

	public final void menuItemSelected(Player<?> player, int pMenuKey) {
		if (pMenuKey == IPlayerPopupMenuKeys.KEY_MORE_ACTION) {
			switchPopup(player);
			return;
		}
		prePerform(pMenuKey);
		ClientAction action = actionMapping(popupIndexes.get(popupIndexIndex)).get(pMenuKey);
		if (action == null && pMenuKey == IPlayerPopupMenuKeys.KEY_CHANGE_ACTION) {
			action = ClientAction.CHANGE_ACTION;
		}
		if (action != null) {
			logicModule.perform(player, action);
		}
		postPerform(pMenuKey);
		menuOpen = false;
	}

	private void switchPopup(Player<?> player) {
		popupIndexIndex = (popupIndexIndex + 1) % popupIndexes.size();
		fPopupMenu = popupMenus.get(popupIndexIndex);
		showPopupMenuForPlayer(player);
	}

	protected abstract Map<Integer, ClientAction> actionMapping(int menuIndex);

	protected Map<Integer, ClientAction> genericBlockMapping() {
		return new HashMap<Integer, ClientAction>() {{
			put(IPlayerPopupMenuKeys.KEY_BLOCK, ClientAction.BLOCK);
			put(IPlayerPopupMenuKeys.KEY_STAB, ClientAction.STAB);
			put(IPlayerPopupMenuKeys.KEY_CHAINSAW, ClientAction.CHAINSAW);
			put(IPlayerPopupMenuKeys.KEY_PROJECTILE_VOMIT, ClientAction.PROJECTILE_VOMIT);
			put(IPlayerPopupMenuKeys.KEY_TREACHEROUS, ClientAction.TREACHEROUS);
			put(IPlayerPopupMenuKeys.KEY_WISDOM, ClientAction.WISDOM);
			put(IPlayerPopupMenuKeys.KEY_RAIDING_PARTY, ClientAction.RAIDING_PARTY);
			put(IPlayerPopupMenuKeys.KEY_LOOK_INTO_MY_EYES, ClientAction.LOOK_INTO_MY_EYES);
			put(IPlayerPopupMenuKeys.KEY_BALEFUL_HEX, ClientAction.BALEFUL_HEX);
			put(IPlayerPopupMenuKeys.KEY_BLACK_INK, ClientAction.BLACK_INK);
			put(IPlayerPopupMenuKeys.KEY_BREATHE_FIRE, ClientAction.BREATHE_FIRE);
			put(IPlayerPopupMenuKeys.KEY_THEN_I_STARTED_BLASTIN, ClientAction.THEN_I_STARTED_BLASTIN);
			put(IPlayerPopupMenuKeys.KEY_AUTO_GAZE_ZOAT, ClientAction.AUTO_GAZE_ZOAT);
			put(IPlayerPopupMenuKeys.KEY_INCORPOREAL, ClientAction.INCORPOREAL);
			put(IPlayerPopupMenuKeys.KEY_ILL_CARRY_YOU, ClientAction.ILL_CARRY_YOU);
		}};
	}

	public void setClickable(boolean pClickable) {
		fClickable = pClickable;
	}

	public boolean isClickable() {
		return (fClickable && !getClient().getUserInterface().isBackgroundInteractionBlocked()
			&& getClient().getUserInterface().getDialogManager().isDialogHidden() &&
			(fPopupMenu == null || !fPopupMenu.isVisible()));
	}

	public boolean isSelectable() {
		return fPopupMenu == null || !fPopupMenu.isVisible();
	}

	@SuppressWarnings("BooleanMethodIsAlwaysInverted")
	public final boolean actionKeyPressed(ActionKey pActionKey) {
		return actionKeyPressed(pActionKey, popupIndexes.get(popupIndexIndex));
	}

	protected boolean actionKeyPressed(ActionKey pActionKey, int menuIndex) {
		return handleResize(pActionKey);
	}

	public boolean handleResize(ActionKey pActionKey) {
		GameMenuBar gameMenuBar = getClient().getUserInterface().getGameMenuBar();
		switch (pActionKey) {
			case RESIZE_LARGER:
			case RESIZE_LARGER2:
			case RESIZE_LARGER3:
				gameMenuBar.increaseScaling();
				return true;
			case RESIZE_RESET:
			case RESIZE_RESET2:
			case RESIZE_RESET3:
				gameMenuBar.resetScaling();
				return true;
			case RESIZE_SMALLER:
			case RESIZE_SMALLER2:
			case RESIZE_SMALLER3:
			case RESIZE_SMALLER4:
				gameMenuBar.decreaseScaling();
				return true;
			case PLAYER_ACTION_MORE_ACTIONS:
				Player<?> selectedPlayer = getClient().getClientData().getSelectedPlayer();
				switchPopup(selectedPlayer);
				return true;
			default:
				break;
		}
		return false;
	}

	public boolean isInitDragAllowed(@SuppressWarnings("unused") FieldCoordinate pCoordinate) {
		return false;
	}

	public boolean isDragAllowed(@SuppressWarnings("unused") FieldCoordinate pCoordinate) {
		return false;
	}

	public boolean isDropAllowed(@SuppressWarnings("unused") FieldCoordinate pCoordinate) {
		return false;
	}

	public ImageIcon createMenuIcon(IconCache iconCache, String iconProperty) {
		return new ImageIcon(iconCache.getIconByProperty(iconProperty, pitchDimensionProvider));
	}

	protected void determineCursor(InteractionResult result) {
		UtilClientCursor.setDefaultCursor(getClient().getUserInterface());
		evaluateCursorResult(result).ifPresent(
			property -> UtilClientCursor.setCustomCursor(getClient().getUserInterface(), property));
	}

	private Optional<String> evaluateCursorResult(InteractionResult result) {
		switch (result.getKind()) {
			case PERFORM:
				return Optional.ofNullable(validCursor());
			case INVALID:
				return Optional.of(invalidCursor());
			default:
				return Optional.empty();
		}
	}

	protected String validCursor() {
		return null;
	}

	protected String invalidCursor() {
		return null;
	}

	protected JMenuItem menuItem(MenuItemConfig config) {
		JMenuItem item = new JMenuItem(pitchDimensionProvider, config.getTitle(),
			createMenuIcon(getClient().getUserInterface().getIconCache(), config.getIconProperty()));
		item.setMnemonic(config.getKeyEvent());
		item.setAccelerator(KeyStroke.getKeyStroke(config.getKeyEvent(), 0));
		return item;
	}

	protected LinkedHashMap<ClientAction, MenuItemConfig> itemConfigs(ActionContext actionContext) {
		return new LinkedHashMap<>();
	}

	protected Map<Influences, Map<ClientAction, MenuItemConfig>> influencedItemConfigs() {
		return new HashMap<>();
	}

	protected Map<Integer, List<JMenuItem>> menuItems(ActionContext actionContext) {
		Map<ClientAction, MenuItemConfig> configs = new HashMap<>(itemConfigs(actionContext));
		configs.putIfAbsent(ClientAction.CHANGE_ACTION,
			new MenuItemConfig("Change action", IIconProperty.ACTION_CHANGE_ACTION, IPlayerPopupMenuKeys.KEY_CHANGE_ACTION));

		influencedItemConfigs().entrySet().stream().filter(entry -> actionContext.getInfluences()
				.contains(entry.getKey())) // filter for influences present in current context
			.flatMap(entry -> entry.getValue().entrySet().stream() // only allow actions defined in influence to be affected
				.filter(influenceEntry -> entry.getKey().getInfluencedActions().contains(influenceEntry.getKey())))
			.filter(entry -> configs.containsKey(entry.getKey()))
			.forEach(entry -> configs.put(entry.getKey(), entry.getValue()));

		return actionContext.getActions().stream()
			// changing the action belongs to the first menu, like ending the activation
			.collect(Collectors.groupingBy(action -> action == ClientAction.CHANGE_ACTION ? 0 : menuIndex(action)))
			.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
				entry -> entry.getValue().stream().map(configs::get).map(this::menuItem).collect(Collectors.toList())));
	}

	protected int menuIndex(ClientAction action) {
		return 0;
	}

	protected void createAndShowPopupMenuForPlayer(Player<?> pPlayer, ActionContext actionContext) {
		createAndShowPopupMenuForPlayer(pPlayer, actionContext, new ArrayList<>());
	}

	protected void createAndShowPopupMenuForPlayer(Player<?> pPlayer, ActionContext actionContext,
																								 List<JMenuItem> prepopulated) {
		// after rolling for Squig Rage the declared action may be changed as long as nothing else has been done
		if (logicModule.isChangeActionAvailable(pPlayer) && !actionContext.getActions().contains(ClientAction.CHANGE_ACTION)) {
			actionContext.add(ClientAction.CHANGE_ACTION);
		}
		Map<Integer, List<JMenuItem>> menuItemMap = menuItems(actionContext);
		List<Integer> indexes = menuItemMap.keySet().stream().sorted().collect(Collectors.toList());
		popupIndexes.clear();
		popupIndexIndex = 0;
		if (!indexes.isEmpty()) {
			popupIndexes.addAll(indexes);
			Integer firstIndex = indexes.get(0);
			menuItemMap.get(firstIndex).addAll(0, prepopulated);
			if (!menuItemMap.get(firstIndex).isEmpty()) {
				createPopupMenus(menuItemMap.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue)
					.collect(Collectors.toList()));
				showPopupMenuForPlayer(pPlayer);
			}
		} else {
			popupIndexes.add(0);
		}
	}

	protected List<JMenuItem> uiOnlyMenuItems() {
		return new ArrayList<>();
	}

	protected void createAndShowPopupMenuForActingPlayer(ActionContext actionContext) {
		Game game = getClient().getGame();
		UserInterface userInterface = getClient().getUserInterface();
		userInterface.getFieldComponent().getLayerUnderPlayers().clearMovePath();

		ActingPlayer actingPlayer = game.getActingPlayer();
		List<JMenuItem> menuItemList = new ArrayList<>(uiOnlyMenuItems());
		createAndShowPopupMenuForPlayer(actingPlayer.getPlayer(), actionContext, menuItemList);
	}
}
