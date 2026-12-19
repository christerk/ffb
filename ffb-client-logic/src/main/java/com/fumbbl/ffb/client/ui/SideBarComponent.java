package com.fumbbl.ffb.client.ui;

import com.fumbbl.ffb.BoxType;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.DugoutDimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.FontCache;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.UiDimensionProvider;
import com.fumbbl.ffb.client.UserInterface;
import com.fumbbl.ffb.client.layout.LayoutPanel;
import com.fumbbl.ffb.client.util.MarkerService;
import com.fumbbl.ffb.model.Player;

import javax.swing.Box;
import javax.swing.BoxLayout;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;

/**
 * @author Kalimar
 */
public class SideBarComponent extends LayoutPanel implements MouseMotionListener {

	private final FantasyFootballClient fClient;
	private final boolean fHomeSide;
	private final PlayerDetailComponent fPlayerDetail;
	private final BoxComponent fBoxComponent;
	private final BoxButtonComponent fBoxButtons;
	private final ResourceComponent fResourceComponent;
	private final TurnDiceStatusComponent fTurnDiceStatusComponent;
	private final StyleProvider styleProvider;
	private final UiDimensionProvider uiDimensionProvider;
	private ClientLayout renderedLayout;
	private double renderedGuiScale;
	private Dimension renderedSize;

	public SideBarComponent(FantasyFootballClient pClient, boolean pHomeSide, UiDimensionProvider uiDimensionProvider,
													DugoutDimensionProvider dugoutDimensionProvider, StyleProvider styleProvider, FontCache fontCache,
													MarkerService markerService) {
		super(Component.SIDEBAR, uiDimensionProvider);
		fClient = pClient;
		this.styleProvider = styleProvider;
		this.uiDimensionProvider = uiDimensionProvider;
		fHomeSide = pHomeSide;
		fPlayerDetail = new PlayerDetailComponent(this, uiDimensionProvider, styleProvider, fontCache);
		fBoxComponent = new BoxComponent(this, uiDimensionProvider, dugoutDimensionProvider, styleProvider, fontCache, markerService);
		fBoxButtons = new BoxButtonComponent(this, uiDimensionProvider, styleProvider, fontCache);
		fResourceComponent = new ResourceComponent(this, uiDimensionProvider, styleProvider);
		fTurnDiceStatusComponent = new TurnDiceStatusComponent(this, uiDimensionProvider, styleProvider);
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		addComponents();
		fPlayerDetail.addMouseMotionListener(this);
		fBoxComponent.addMouseMotionListener(this);
		fBoxButtons.addMouseMotionListener(this);
		fResourceComponent.addMouseMotionListener(this);
		fTurnDiceStatusComponent.addMouseMotionListener(this);
	}

	public void layoutChanged() {
		if (renderedLayout != uiDimensionProvider.getLayout()
				|| renderedGuiScale != uiDimensionProvider.effectiveScale()
				|| !getSize().equals(renderedSize)) {
			refreshGraphics();
		}
	}

	public void refreshGraphics() {
		initLayout();
		refresh();
		renderedLayout = uiDimensionProvider.getLayout();
		renderedGuiScale = uiDimensionProvider.effectiveScale();
		renderedSize = getSize();
	}

	public void initLayout() {
		fPlayerDetail.initLayout();
		fBoxComponent.initLayout();
		fBoxButtons.initLayout();
		fResourceComponent.initLayout();
		fTurnDiceStatusComponent.initLayout();

		invalidate();
		doLayout();

		if (isBoxOpen()) {
			fPlayerDetail.setBounds(fBoxComponent.getBounds());
		} else {
			fBoxComponent.setBounds(fPlayerDetail.getBounds());
		}

		fPlayerDetail.initGraphics();
		fBoxComponent.initGraphics();
		fBoxButtons.initGraphics();
		fResourceComponent.initGraphics();
		fTurnDiceStatusComponent.initGraphics();
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	public BoxComponent getBoxComponent() {
		return fBoxComponent;
	}

	public TurnDiceStatusComponent getTurnDiceStatusComponent() {
		return fTurnDiceStatusComponent;
	}

	public boolean isHomeSide() {
		return fHomeSide;
	}

	public BoxType getOpenBox() {
		return fBoxComponent.getOpenBox();
	}

	public void openBox(BoxType pBox) {
		fBoxButtons.openBox(pBox);
		if (isBoxOpen()) {
			fBoxComponent.openBox(pBox);
		} else {
			fBoxComponent.openBox(pBox);
			removeAll();
			addComponents();
			revalidate();
		}
		fBoxComponent.refresh();
		// close other side (only one side may be open @ any time)
		UserInterface userInterface = getClient().getUserInterface();
		SideBarComponent otherSideBar = isHomeSide() ? userInterface.getSideBarAway() : userInterface.getSideBarHome();
		otherSideBar.closeBox();
	}

	public void closeBox() {
		fBoxButtons.closeBox();
		if (isBoxOpen()) {
			fBoxComponent.closeBox();
			removeAll();
			addComponents();
			revalidate();
		} else {
			fBoxComponent.closeBox();
		}
		fPlayerDetail.refresh();
	}

	private void addComponents() {
		if (isBoxOpen()) {
			add(fBoxComponent);
		} else {
			add(fPlayerDetail);
		}
		add(fBoxButtons);
		add(fTurnDiceStatusComponent);
		add(Box.createVerticalGlue());
		add(fResourceComponent);
	}

	public boolean isBoxOpen() {
		return (fBoxComponent.getOpenBox() != null);
	}

	public void init() {
		fBoxButtons.refresh();
		if (isBoxOpen()) {
			fBoxComponent.refresh();
		} else {
			fPlayerDetail.refresh();
		}
		fBoxComponent.initObserver();
		fResourceComponent.init();
		fTurnDiceStatusComponent.init();
	}

	public void refresh() {
		fBoxButtons.refresh();
		if (isBoxOpen()) {
			fBoxComponent.refresh();
		} else {
			fPlayerDetail.refresh();
		}
		fResourceComponent.refresh();
		fTurnDiceStatusComponent.refresh();
	}

	@Override
	protected void paintComponent(Graphics graphics) {
			super.paintComponent(graphics);

			if (styleProvider.getFrameBackground() != null) {
					graphics.setColor(styleProvider.getFrameBackground());
					graphics.fillRect(0, 0, getWidth(), getHeight());
			}
	}

	public Player<?> getPlayer() {
		return fPlayerDetail.getPlayer();
	}

	public void mouseMoved(MouseEvent pMouseEvent) {
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);
	}

	public void mouseDragged(MouseEvent pMouseEvent) {
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);
	}

}
