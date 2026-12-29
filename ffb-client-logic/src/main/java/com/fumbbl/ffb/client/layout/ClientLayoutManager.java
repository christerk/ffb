package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JLayeredPane;
import javax.swing.SwingUtilities;

import java.awt.Dimension;
import java.awt.geom.Area;

import static com.fumbbl.ffb.client.Component.*;

public abstract class ClientLayoutManager {

	// Dependencies
	final UserInterface userInterface;
	private final JDesktopPane desktop;

	// Configuration
	protected final ClientLayout layout;
	protected LayoutSettings settings;

	// Composition
	private final LayoutComposition composition;
	private final LayoutRoot root;
	LayoutPanel content;

	// Components
	protected final LayoutPanel homeSidebar;
	protected final LayoutPanel awaySidebar;
	protected final LayoutPanel field;
	protected final LayoutPanel score;
	protected final LayoutPanel log;
	protected final LayoutPanel chat;

	// Reference dimensions
	final Dimension pitch;
	private final Dimension scoreBoard;
	final int sidebarWidth;
	private Dimension referenceSize;

	// Runtime state
	private Dimension appliedSize;
	double viewportScale;
	private double guiScale;

	protected ClientLayoutManager(UserInterface userInterface, LayoutSettings settings) {
		this.userInterface = userInterface;
		this.desktop = userInterface.getDesktop();
		this.settings = settings;

		root = new LayoutRoot(userInterface.getIconCache(), userInterface.getStyleProvider());

		homeSidebar = userInterface.getSideBarHome();
		awaySidebar = userInterface.getSideBarAway();
		field = userInterface.getFieldComponent();
		score = userInterface.getScoreBar();
		log = userInterface.getLog();
		chat = userInterface.getChat();

		layout = settings.getLayout();
		guiScale = settings.getGuiScale();

		pitch = FIELD.dimension(layout);
		scoreBoard = SCORE_BOARD.dimension(layout);
		sidebarWidth = SIDEBAR.dimension(layout).width;
		composition = new LayoutComposition(field);
	}

	public static ClientLayoutManager create(UserInterface userInterface,
			LayoutSettings settings) {

		switch (settings.getLayout()) {
			case LANDSCAPE:
			case WIDE:
				return new LandscapeLayout(userInterface, settings);

			case PORTRAIT:
				return new PortraitLayout(userInterface, settings);

			case SQUARE:
				return new SquareLayout(userInterface, settings);

			default:
				throw new IllegalArgumentException(
						"Unsupported layout: " + settings.getLayout());
		}
	}

	// Composition
	protected LayoutPanel row(LayoutPanel... components) {
		return composition.arrange(true, components);
	}

	protected LayoutPanel column(LayoutPanel... components) {
		return composition.arrange(false, components);
	}

	protected LayoutPanel expand(LayoutPanel component) {
		return composition.expand(component);
	}

	protected void setContent(LayoutPanel content) {
		this.content = content;
		referenceSize = content.referenceSize(layout);
		root.add(content, JLayeredPane.DEFAULT_LAYER);
	}

	protected void addOverlay(JComponent overlay) {
		root.add(overlay, JLayeredPane.PALETTE_LAYER);
	}

	// Layout behaviour
	protected boolean preserveWidth() {
		return false;
	}

	protected boolean preservePitchSize() {
		return true;
	}

	protected boolean fillWidth() {
		return false;
	}

	protected boolean fillHeight() {
		return false;
	}

	// Accessors
	public JComponent getRoot() {
		return root;
	}

	public ClientLayout getLayout() {
		return layout;
	}

	// Events
	public void windowResized() {
		Dimension available = desktop.getSize();

		if (available.equals(appliedSize)) {
			return;
		}

		if (available.width <= 0 || available.height <= 0) {
			return;
		}

		viewportScale = calculateViewportScale(available);
		applyLayout();
	}

	public void resetWindowSize() {
		userInterface.getWindowSizing().setContentSize(defaultContentSize());

		appliedSize = null;
		windowResized();
	}

	public void settingsChanged(LayoutSettings settings) {
		boolean previousFillWidth = fillWidth();
		boolean previousFillHeight = fillHeight();

		this.settings = settings;

		if (guiScale != settings.getGuiScale()) {
			guiScaleChanged(settings.getGuiScale());
		} else if (previousFillWidth != fillWidth() || previousFillHeight != fillHeight()) {
			applyLayout();
		}
	}

	private void guiScaleChanged(double scale) {
		guiScale = scale;

		if (preserveWidth()) {
			applyLayout();
		} else {
			resizeWidth();
		}
	}

	// Layout application
	private void applyLayout() {
		sizeComponents();

		int width = preserveWidth() ? contentWidth() : content.getPreferredSize().width;

		layoutContent(width);
	}

	void resizeWidth() {
		sizeComponents();

		int width = content.getPreferredSize().width;

		userInterface.getWindowSizing().setContentSize(new Dimension(width, desktop.getHeight()));

		layoutContent(width);
	}

	protected void layoutContent(int width) {
		int height = fillHeight() ? desktop.getHeight() : contentHeight();

		if (fillWidth()) {
			width = desktop.getWidth();
		}

		root.setBounds((desktop.getWidth() - width) / 2, 0, width, height);
		content.setBounds(0, 0, width, height);
		root.validate();

		root.setBackgroundArea(backgroundArea(), runtimeGuiScale());

		appliedSize = desktop.getSize();

		userInterface.refreshLayout(runtimeGuiScale(), pitchScale());
	}

	private Area backgroundArea() {
		Area area = new Area();

		for (LayoutPanel panel : new LayoutPanel[] { homeSidebar, awaySidebar, score }) {
			area.add(new Area(SwingUtilities.convertRectangle(panel.getParent(), panel.getBounds(), root)));
		}

		return area;
	}

	private void sizeComponents() {
		double gui = runtimeGuiScale();
		double scale = pitchScale();

		int sidebar = (int) (sidebarWidth * gui);
		int scoreHeight = (int) (scoreBoard.height * gui);
		int pitchWidth = (int) Math.round(pitch.width * scale);
		int pitchHeight = (int) Math.round(pitch.height * scale);

		setPreferredSize(homeSidebar, sidebar, 0);
		setPreferredSize(awaySidebar, sidebar, 0);
		setPreferredSize(field, pitchWidth, pitchHeight);
		setPreferredSize(score, 0, scoreHeight);
	}

	private void setPreferredSize(JComponent component, int width, int height) {
		component.setPreferredSize(new Dimension(width, height));

		// Changing the preferred size alone does not invalidate the layout hierarchy.
		// Explicitly invalidate so root.validate() applies the new dimensions
		// before we rebuild the component's graphics buffers.
		component.invalidate();
	}

	// Dimensions

	public Dimension defaultContentSize() {
		return new Dimension((int) Math.ceil(referenceWidth()), referenceHeight());
	}

	private double referenceWidth() {
		if (preserveWidth()) {
			return referenceSize.width;
		}

		int guiWidth = referenceSize.width - pitch.width;

		return guiWidth * guiScale + pitch.width * pitchFactor();
	}

	private int referenceHeight() {
		return referenceSize.height;
	}

	private int contentWidth() {
		return (int) Math.round(referenceWidth() * viewportScale);
	}

	private int contentHeight() {
		return (int) Math.round(referenceHeight() * viewportScale);
	}

	// Scaling
	private double calculateViewportScale(Dimension available) {
		return Math.min(
				available.width / referenceWidth(),
				(double) available.height / referenceHeight());
	}

	public double guiScaleFor(Dimension available) {
		return guiScale * calculateViewportScale(available);
	}

	double runtimeGuiScale() {
		return guiScale * viewportScale;
	}

	protected double pitchFactor() {
		if (preservePitchSize()) {
			return 1.0;
		}

		int guiHeight = referenceHeight() - pitch.height;
		double availableHeight = referenceHeight() - guiHeight * guiScale;

		return availableHeight / pitch.height;
	}

	double pitchScale() {
		return pitchFactor() * viewportScale;
	}

}