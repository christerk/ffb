package com.fumbbl.ffb.client;

import com.fumbbl.ffb.BloodSpot;
import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.DiceDecoration;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.MoveSquare;
import com.fumbbl.ffb.PushbackSquare;
import com.fumbbl.ffb.RangeRuler;
import com.fumbbl.ffb.TrackNumber;
import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.client.layer.FieldLayerBloodspots;
import com.fumbbl.ffb.client.layer.FieldLayerEnhancements;
import com.fumbbl.ffb.client.layer.FieldLayerMarker;
import com.fumbbl.ffb.client.layer.FieldLayerOverPlayers;
import com.fumbbl.ffb.client.layer.FieldLayerPitch;
import com.fumbbl.ffb.client.layer.FieldLayerPlayers;
import com.fumbbl.ffb.client.layer.FieldLayerRangeGrid;
import com.fumbbl.ffb.client.layer.FieldLayerRangeRuler;
import com.fumbbl.ffb.client.layer.FieldLayerSketches;
import com.fumbbl.ffb.client.layer.FieldLayerTackleZones;
import com.fumbbl.ffb.client.layer.FieldLayerTeamLogo;
import com.fumbbl.ffb.client.layer.FieldLayerUnderPlayers;
import com.fumbbl.ffb.client.layout.LayoutPanel;
import com.fumbbl.ffb.client.overlay.Overlay;
import com.fumbbl.ffb.client.overlay.sketch.ClientSketchManager;
import com.fumbbl.ffb.client.state.ClientState;
import com.fumbbl.ffb.client.state.logic.LogicModule;
import com.fumbbl.ffb.client.util.UtilClientThrowTeamMate;
import com.fumbbl.ffb.marking.FieldMarker;
import com.fumbbl.ffb.marking.PlayerMarker;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.change.IModelChangeObserver;
import com.fumbbl.ffb.model.change.ModelChange;
import com.fumbbl.ffb.model.sketch.SketchState;
import com.fumbbl.ffb.model.stadium.OnPitchEnhancement;

import javax.swing.ToolTipManager;
import javax.swing.event.MouseInputListener;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * @author j129340
 */
public class FieldComponent extends LayoutPanel implements IModelChangeObserver, MouseInputListener {

	private final FantasyFootballClient fClient;

	private final FieldLayerPitch fLayerField;
	private final FieldLayerTeamLogo fLayerTeamLogo;
	private final FieldLayerBloodspots fLayerBloodspots;
	private final FieldLayerRangeGrid fLayerRangeGrid;
	private final FieldLayerMarker fLayerMarker;
	private final FieldLayerUnderPlayers fLayerUnderPlayers;
	private final FieldLayerPlayers fLayerPlayers;
	private final FieldLayerOverPlayers fLayerOverPlayers;
	private final FieldLayerRangeRuler fLayerRangeRuler;
	private final FieldLayerEnhancements layerEnhancements;
	private final FieldLayerSketches layerSketches;
	private final FieldLayerTackleZones layerTackleZones;
	private BufferedImage fImage;
	private ClientLayout renderedLayout;
	private double renderedPitchScale;

	// we need to keep some old model values for a redraw (if those get set to null)
	private FieldCoordinate fBallCoordinate;
	private FieldCoordinate fBombCoordinate;
	private final Map<String, FieldCoordinate> fCoordinateByPlayerId;

	private final PitchViewport pitchViewport;

	public FieldComponent(FantasyFootballClient pClient, PitchDimensionProvider pitchDimensionProvider,
												PitchViewport pitchViewport, FontCache fontCache, ClientSketchManager sketchManager,
												StyleProvider styleProvider) {

		super(Component.FIELD, pitchDimensionProvider);
		fClient = pClient;
		this.pitchViewport = pitchViewport;
		fLayerField = new FieldLayerPitch(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerTeamLogo = new FieldLayerTeamLogo(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerBloodspots = new FieldLayerBloodspots(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerRangeGrid = new FieldLayerRangeGrid(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerMarker = new FieldLayerMarker(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerUnderPlayers = new FieldLayerUnderPlayers(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerPlayers = new FieldLayerPlayers(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerOverPlayers = new FieldLayerOverPlayers(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		fLayerRangeRuler = new FieldLayerRangeRuler(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		layerEnhancements = new FieldLayerEnhancements(pClient, pitchDimensionProvider, pitchViewport, fontCache);
		layerSketches = new FieldLayerSketches(pClient, pitchDimensionProvider, pitchViewport, fontCache, sketchManager);
		layerTackleZones = new FieldLayerTackleZones(pClient, pitchDimensionProvider, pitchViewport, fontCache, styleProvider);

		fCoordinateByPlayerId = new HashMap<>();

		addMouseListener(this);
		addMouseMotionListener(this);

		ToolTipManager.sharedInstance().registerComponent(this);

		refresh();

	}

	public void layoutChanged() {
		Dimension size = pitchViewport.fieldSize();
		if (fImage == null || fImage.getWidth() != size.width || fImage.getHeight() != size.height
				|| renderedLayout != pitchViewport.getLayout()
				|| renderedPitchScale != pitchViewport.effectiveScale()) {
			refreshGraphics();
		}
	}

	public void refreshGraphics() {
		fLayerField.initLayout();
		fLayerTeamLogo.initLayout();
		fLayerBloodspots.initLayout();
		fLayerRangeGrid.initLayout();
		fLayerMarker.initLayout();
		fLayerUnderPlayers.initLayout();
		fLayerPlayers.initLayout();
		fLayerOverPlayers.initLayout();
		fLayerRangeRuler.initLayout();
		layerEnhancements.initLayout();
		layerSketches.initLayout();
		layerTackleZones.initLayout();

		Dimension size = pitchViewport.fieldSize();
		fImage = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		refreshField();
		restoreThrownPlayer();
		renderedLayout = pitchViewport.getLayout();
		renderedPitchScale = pitchViewport.effectiveScale();
	}

	private void restoreThrownPlayer() {
		FantasyFootballClient client = getClient();
		ClientReplayer replayer = client.getReplayer();
		// Restoring the overlay relies on live model updates to clear it.
		if (client.getMode() != ClientMode.REPLAY && (replayer == null || !replayer.isReplaying())) {
			UtilClientThrowTeamMate.updateThrownPlayer(client);
			refresh();
		}
	}

	public FieldLayerPitch getLayerField() {
		return fLayerField;
	}

	public FieldLayerTeamLogo getLayerTeamLogo() {
		return fLayerTeamLogo;
	}

	public FieldLayerBloodspots getLayerBloodspots() {
		return fLayerBloodspots;
	}

	public FieldLayerRangeGrid getLayerRangeGrid() {
		return fLayerRangeGrid;
	}

	public FieldLayerMarker getLayerMarker() {
		return fLayerMarker;
	}

	public FieldLayerUnderPlayers getLayerUnderPlayers() {
		return fLayerUnderPlayers;
	}

	public FieldLayerPlayers getLayerPlayers() {
		return fLayerPlayers;
	}

	public FieldLayerOverPlayers getLayerOverPlayers() {
		return fLayerOverPlayers;
	}

	public FieldLayerRangeRuler getLayerRangeRuler() {
		return fLayerRangeRuler;
	}

	public FieldLayerEnhancements getLayerEnhancements() {
		return layerEnhancements;
	}

	public FieldLayerSketches getLayerSketches() {
		return layerSketches;
	}

	public FieldLayerTackleZones getLayerTackleZones() {
    return layerTackleZones;
  }

	public synchronized void refresh() {

		Rectangle updatedArea = combineRectangles(new Rectangle[]{getLayerField().fetchUpdatedArea(),
			getLayerTeamLogo().fetchUpdatedArea(), getLayerEnhancements().fetchUpdatedArea(),
			getLayerBloodspots().fetchUpdatedArea(),
			getLayerRangeGrid().fetchUpdatedArea(), getLayerMarker().fetchUpdatedArea(),
			getLayerUnderPlayers().fetchUpdatedArea(), getLayerTackleZones().fetchUpdatedArea(),
			getLayerPlayers().fetchUpdatedArea(), getLayerOverPlayers().fetchUpdatedArea(), 
			getLayerRangeRuler().fetchUpdatedArea(), getLayerSketches().fetchUpdatedArea(),
		});

		if (updatedArea != null) {
			refresh(updatedArea);
		}

	}

	public synchronized void refresh(Rectangle pUpdatedArea) {

		Graphics2D g2d = fImage.createGraphics();

		if (pUpdatedArea != null) {
			g2d.setClip(pUpdatedArea.x, pUpdatedArea.y, pUpdatedArea.width, pUpdatedArea.height);
		}

		g2d.drawImage(getLayerField().getImage(), 0, 0, null);
		g2d.drawImage(getLayerTeamLogo().getImage(), 0, 0, null);
		g2d.drawImage(getLayerEnhancements().getImage(), 0, 0, null);
		g2d.drawImage(getLayerBloodspots().getImage(), 0, 0, null);
		g2d.drawImage(getLayerRangeGrid().getImage(), 0, 0, null);
		g2d.drawImage(getLayerMarker().getImage(), 0, 0, null);
		g2d.drawImage(getLayerUnderPlayers().getImage(), 0, 0, null);
		g2d.drawImage(getLayerTackleZones().getImage(), 0, 0, null);
		g2d.drawImage(getLayerPlayers().getImage(), 0, 0, null);
		g2d.drawImage(getLayerOverPlayers().getImage(), 0, 0, null);
		g2d.drawImage(getLayerRangeRuler().getImage(), 0, 0, null);
		g2d.drawImage(getLayerSketches().getImage(), 0, 0, null);

		g2d.dispose();

		if (pUpdatedArea != null) {
			repaint(pUpdatedArea);
		} else {
			repaint();
		}

	}

	public synchronized void update(ModelChange pModelChange) {
		if ((pModelChange == null) || (pModelChange.getChangeId() == null)) {
			return;
		}
		Game game = getClient().getGame();
		FieldModel fieldModel = game.getFieldModel();
		switch (pModelChange.getChangeId()) {
			case FIELD_MODEL_ADD_BLOOD_SPOT:
				getLayerBloodspots().drawBloodspot((BloodSpot) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_DICE_DECORATION:
				getLayerOverPlayers().drawDiceDecoration((DiceDecoration) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_FIELD_MARKER:
				getLayerMarker().drawFieldMarker((FieldMarker) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_MOVE_SQUARE:
				getLayerOverPlayers().drawMoveSquare((MoveSquare) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_PLAYER_MARKER:
				getLayerPlayers().updatePlayerMarker((PlayerMarker) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_PUSHBACK_SQUARE:
				getLayerOverPlayers().drawPushbackSquare((PushbackSquare) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_TRACK_NUMBER:
				getLayerUnderPlayers().drawTrackNumber((TrackNumber) pModelChange.getValue());
				break;
			case FIELD_MODEL_ADD_TRAP_DOOR:
				getLayerEnhancements().addEnhancement((OnPitchEnhancement) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_DICE_DECORATION:
				getLayerOverPlayers().removeDiceDecoration((DiceDecoration) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_FIELD_MARKER:
				getLayerMarker().removeFieldMarker((FieldMarker) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_MOVE_SQUARE:
				getLayerOverPlayers().removeMoveSquare((MoveSquare) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_PLAYER_MARKER:
				getLayerPlayers().updatePlayerMarker((PlayerMarker) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_PUSHBACK_SQUARE:
				getLayerOverPlayers().removePushbackSquare((PushbackSquare) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_TRACK_NUMBER:
				getLayerUnderPlayers().removeTrackNumber((TrackNumber) pModelChange.getValue());
				break;
			case FIELD_MODEL_REMOVE_TRAP_DOOR:
				getLayerEnhancements().removeEnhancement((OnPitchEnhancement) pModelChange.getValue());
				break;
			case FIELD_MODEL_SET_BALL_COORDINATE:
				if (fBallCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(fBallCoordinate, false);
				}
				FieldCoordinate ballCoordinate = (FieldCoordinate) pModelChange.getValue();
				if (ballCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(ballCoordinate, false);
				}
				fBallCoordinate = ballCoordinate;
				break;
			case FIELD_MODEL_SET_BALL_MOVING:
				getLayerPlayers().updateBallAndPlayers(fieldModel.getBallCoordinate(), false);
				break;
			case FIELD_MODEL_SET_OUT_OF_BOUNDS:
				if (fBombCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(fBombCoordinate, false);
				} else {
					getLayerPlayers().updateBallAndPlayers(fieldModel.getBallCoordinate(), false);
				}
				break;
			case FIELD_MODEL_SET_BOMB_COORDINATE:
				if (fBombCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(fBombCoordinate, false);
				}
				FieldCoordinate bombCoordinate = (FieldCoordinate) pModelChange.getValue();
				if (bombCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(bombCoordinate, false);
				}
				fBombCoordinate = bombCoordinate;
				break;
			case FIELD_MODEL_SET_BOMB_MOVING:
				getLayerPlayers().updateBallAndPlayers(fieldModel.getBombCoordinate(), false);
				break;
			case FIELD_MODEL_SET_PLAYER_COORDINATE:
				FieldCoordinate oldPlayerCoordinate = fCoordinateByPlayerId.get(pModelChange.getKey());
				getLayerTackleZones().init();
				if (oldPlayerCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(oldPlayerCoordinate, true);
				}
				FieldCoordinate playerCoordinate = (FieldCoordinate) pModelChange.getValue();
				if (playerCoordinate != null) {
					getLayerPlayers().updateBallAndPlayers(playerCoordinate, true);
				}
				fCoordinateByPlayerId.put(pModelChange.getKey(), playerCoordinate);
				break;
			case FIELD_MODEL_SET_PLAYER_STATE:
				Player<?> player = game.getPlayerById(pModelChange.getKey());
				FieldCoordinate playerCoordinateForStateChange = fieldModel.getPlayerCoordinate(player);
				boolean playerOverBall = fieldModel.isBallInPlay();
				getLayerTackleZones().init();
				getLayerPlayers().updateBallAndPlayers(playerCoordinateForStateChange, playerOverBall);
				break;
			case FIELD_MODEL_SET_RANGE_RULER:
				getLayerRangeRuler().drawRangeRuler((RangeRuler) pModelChange.getValue());
				break;
			case FIELD_MODEL_SET_WEATHER:
				getLayerField().drawWeather((Weather) pModelChange.getValue());
				break;
			case GAME_SET_SETUP_OFFENSE:
			case GAME_SET_HOME_PLAYING:
			case GAME_SET_TURN_MODE:
				getLayerUnderPlayers().init();
				getLayerTackleZones().init();
				break;
			case SKETCH_UPDATE:
				getLayerSketches().draw((SketchState) pModelChange.getValue());
				refresh();
				break;
			default:
				break;
		}
	}

	public synchronized void init() {
		Game game = getClient().getGame();
		game.addObserver(this);
		refreshField();
		restoreThrownPlayer();
	}

	public synchronized void refreshField() {
		initCoordinates();
		getLayerField().init();
		getLayerTeamLogo().init();
		getLayerEnhancements().init();
		getLayerBloodspots().init();
		getLayerRangeGrid().init();
		getLayerMarker().init();
		getLayerUnderPlayers().init();
		getLayerPlayers().init();
		getLayerOverPlayers().init();
		getLayerRangeRuler().init();
		getLayerSketches().init();
		getLayerTackleZones().init();
		refresh();
	}

	private void initCoordinates() {
		Game game = getClient().getGame();
		FieldModel fieldModel = game.getFieldModel();
		fCoordinateByPlayerId.clear();
		for (Player<?> player : game.getPlayers()) {
			fCoordinateByPlayerId.put(player.getId(), fieldModel.getPlayerCoordinate(player));
		}
		fBallCoordinate = fieldModel.getBallCoordinate();
		fBombCoordinate = fieldModel.getBombCoordinate();
	}

	private Rectangle combineRectangles(Rectangle[] pRectangles) {
		Rectangle result = null;
		for (Rectangle pRectangle : pRectangles) {
			if (pRectangle != null) {
				if (result != null) {
					result.add(pRectangle);
				} else {
					result = pRectangle;
				}
			}
		}
		return result;
	}

	protected void paintComponent(Graphics pGraphics) {
		pGraphics.drawImage(fImage, 0, 0, null);
	}

	// MouseMotionListener
	public void mouseMoved(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);

		Optional<Overlay> overlay = getClient().getActiveOverlay();

		overlay.ifPresent(value -> value.mouseMoved(pMouseEvent));

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mouseMoved(pMouseEvent);
		}
	}

	// MouseMotionListener
	public void mouseDragged(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);

		Optional<Overlay> overlay = getClient().getActiveOverlay();

		if (overlay.isPresent()) {
			overlay.get().mouseDragged(pMouseEvent);
			return;
		}

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mouseDragged(pMouseEvent);
		}
	}

	// MouseListener
	public void mouseClicked(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}
		Optional<Overlay> overlay = getClient().getActiveOverlay();

		if (!pMouseEvent.isShiftDown() && overlay.isPresent()) {
			overlay.get().mouseClicked(pMouseEvent);
			return;
		}

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mouseClicked(pMouseEvent);
		}
	}

	// MouseListener
	public void mouseEntered(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}
		Optional<Overlay> overlay = getClient().getActiveOverlay();

		if (overlay.isPresent()) {
			overlay.get().mouseEntered(pMouseEvent);
			return;
		}

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mouseEntered(pMouseEvent);
		}
	}

	// MouseListener
	public void mouseExited(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}
		Optional<Overlay> overlay = getClient().getActiveOverlay();

		if (overlay.isPresent()) {
			overlay.get().mouseExited(pMouseEvent);
			return;
		}

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mouseExited(pMouseEvent);
		}
	}

	// MouseListener
	public void mousePressed(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}

		Optional<Overlay> overlay = getClient().getActiveOverlay();

		if (!pMouseEvent.isShiftDown() && overlay.isPresent()) {
			overlay.get().mousePressed(pMouseEvent);
			return;
		}

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mousePressed(pMouseEvent);
		}
	}

	// MouseListener
	public void mouseReleased(MouseEvent pMouseEvent) {
		if (isBackgroundInteractionBlocked()) {
			return;
		}
		Optional<Overlay> overlay = getClient().getActiveOverlay();

		if (!pMouseEvent.isShiftDown() && overlay.isPresent()) {
			overlay.get().mouseReleased(pMouseEvent);
			return;
		}

		ClientState<? extends LogicModule, ? extends FantasyFootballClient> uiState = getClient().getClientState();
		if (uiState != null) {
			uiState.mouseReleased(pMouseEvent);
		}
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	private boolean isBackgroundInteractionBlocked() {
		return fClient.getUserInterface().isBackgroundInteractionBlocked();
	}

	public BufferedImage getImage() {
		return fImage;
	}

}
