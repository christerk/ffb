package com.fumbbl.ffb.client.layout;

import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.LayoutSettings;
import com.fumbbl.ffb.client.UserInterface;

import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

import static com.fumbbl.ffb.client.Component.*;

public abstract class ClientLayoutManager {

	protected final UserInterface userInterface;
	private final LayoutComposition composition;
	protected final JDesktopPane desktop;
	protected final JPanel content = new JPanel(new GridBagLayout());

	protected final JComponent homeSidebar;
	protected final JComponent awaySidebar;
	protected final JComponent field;
	protected final JComponent score;
	protected final JComponent log;
	protected final JComponent chat;

	protected final ClientLayout layout;
	protected final Dimension pitch;
	protected final Dimension scoreBoard;
	protected final int sidebarWidth;

	protected double viewportScale;
	protected double guiScale;

	private Dimension appliedSize;

	protected ClientLayoutManager(UserInterface userInterface, LayoutSettings settings) {
		this.userInterface = userInterface;
		this.desktop = userInterface.getDesktop();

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
		composition = new LayoutComposition();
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

	protected JPanel row(JComponent... components) {
		return composition.arrange(true, components);
	}

	protected JPanel column(JComponent... components) {
		return composition.arrange(false, components);
	}

	protected JComponent expand(JComponent component) {
		return composition.expand(component);
	}

	protected void setContent(JPanel root, int fill) {
		GridBagConstraints constraints = new GridBagConstraints();

		constraints.weightx = 1;
		constraints.weighty = 1;
		constraints.anchor = GridBagConstraints.NORTH;
		constraints.fill = fill;

		content.add(root, constraints);
	}

	protected abstract double referenceWidth();

	protected abstract int referenceHeight();

	public abstract double pitchScale();

	protected void sizeComponents() {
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

	public JPanel getContent() {
		return content;
	}

	public ClientLayout getLayout() {
		return layout;
	}

	public double runtimeGuiScale() {
		return guiScale * viewportScale;
	}

	public Dimension defaultContentSize() {
		return new Dimension((int) Math.ceil(referenceWidth()), referenceHeight());
	}

	protected int contentWidth() {
		return (int) Math.round(referenceWidth() * viewportScale);
	}

	protected int contentHeight() {
		return (int) Math.round(referenceHeight() * viewportScale);
	}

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

	protected double calculateViewportScale(Dimension available) {
		return Math.min(
				available.width / referenceWidth(),
				(double) available.height / referenceHeight());
	}

	public double guiScale(Dimension available) {
		return guiScale * calculateViewportScale(available);
	}

	public void guiScaleChanged(double scale) {
		guiScale = scale;
		applyLayout();
	}

	public void install() {
		desktop.add(content, -1);
	}

	public void uninstall() {
		desktop.remove(content);
	}

	public void settingsChanged(LayoutSettings settings) {
		if (guiScale != settings.getGuiScale()) {
			guiScaleChanged(settings.getGuiScale());
		}
	}

	protected void setPreferredSize(JComponent component, int width, int height) {
		component.setPreferredSize(new Dimension(width, height));

		// Changing the preferred size alone does not invalidate the layout hierarchy.
		// Explicitly invalidate so content.validate() applies the new dimensions
		// before we rebuild the component's graphics buffers.
		component.invalidate();
	}

	protected void applyLayout() {
		sizeComponents();
		layoutContent(contentWidth());
	}

	protected void layoutContent(int width) {
		int height = contentHeight();

		content.setBounds((desktop.getWidth() - width) / 2, 0, width, height);
		content.validate();

		appliedSize = desktop.getSize();

		userInterface.refreshLayout(runtimeGuiScale(), pitchScale());
	}
}