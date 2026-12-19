package com.fumbbl.ffb.client.ui;

import com.fumbbl.ffb.client.ActionKeyGroup;
import com.fumbbl.ffb.client.ClientLayout;
import com.fumbbl.ffb.client.ClientReplayer;
import com.fumbbl.ffb.client.Component;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.ParagraphStyle;
import com.fumbbl.ffb.client.StyleProvider;
import com.fumbbl.ffb.client.TextStyle;
import com.fumbbl.ffb.client.layout.LayoutPanel;
import com.fumbbl.ffb.client.util.UiDispatcher;

import javax.swing.BorderFactory;
import javax.swing.text.BadLocationException;
import java.awt.BorderLayout;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Kalimar
 */
public class LogComponent extends LayoutPanel implements MouseMotionListener, IReplayMouseListener {

	private final ChatLogScrollPane fLogScrollPane;
	private final ChatLogTextPane fLogTextPane;

	private final Map<Integer, CommandHighlightArea> fCommandHighlightAreaByCommandNr;
	private CommandHighlightArea fCurrentCommandHighlight;
	private int fMinimumCommandNr;
	private final StyleProvider styleProvider;
	private final DimensionProvider dimensionProvider;
	private ClientLayout renderedLayout;
	private double renderedGuiScale;

	private final FantasyFootballClient fClient;
	private final UiDispatcher uiDispatcher = new UiDispatcher();

	public LogComponent(FantasyFootballClient pClient, StyleProvider styleProvider, DimensionProvider dimensionProvider) {
		super(Component.LOG, dimensionProvider);
		fClient = pClient;
		this.styleProvider = styleProvider;
		this.dimensionProvider = dimensionProvider;
		fLogTextPane = new ChatLogTextPane(styleProvider, dimensionProvider);
		fLogScrollPane = new ChatLogScrollPane(fLogTextPane);
		getClient().getActionKeyBindings().addKeyBindings(fLogScrollPane, ActionKeyGroup.ALL);
		setLayout(new BorderLayout());
		add(fLogScrollPane, BorderLayout.CENTER);

		fLogTextPane.setHighlighter(new CommandHighlighter());
		fLogTextPane.addMouseMotionListener(this);
		fLogScrollPane.addMouseMotionListener(this);
		fCommandHighlightAreaByCommandNr = new HashMap<>();
	}

	public void layoutChanged() {
		if (renderedLayout != dimensionProvider.getLayout()
				|| renderedGuiScale != dimensionProvider.effectiveScale()) {
			refreshGraphics();
		}
	}

	public void refreshGraphics() {
		setBackground(styleProvider.getLogBackground());
		setBorder(BorderFactory.createLineBorder(styleProvider.getFrame()));
		fLogScrollPane.setBackground(styleProvider.getLogBackground());
		fLogTextPane.setBackground(styleProvider.getLogBackground());
		fLogTextPane.update();
		renderedLayout = dimensionProvider.getLayout();
		renderedGuiScale = dimensionProvider.effectiveScale();
	}

	public void append(ParagraphStyle pTextIndent, TextStyle pStyle, String pText) {
		fLogTextPane.append(pTextIndent, pStyle, pText);
	}

	public FantasyFootballClient getClient() {
		return fClient;
	}

	public void markCommandBegin(int pCommandNr) {
		fCurrentCommandHighlight = fCommandHighlightAreaByCommandNr.get(pCommandNr);
		if (fCurrentCommandHighlight == null) {
			fCurrentCommandHighlight = new CommandHighlightArea(pCommandNr);
		}
		int logOffset = fLogTextPane.getChatLogDocument().getEndPosition().getOffset() - 1;
		fCurrentCommandHighlight.setStartPosition(logOffset);
	}

	public void markCommandEnd(int pCommandNr) {
		if (fCurrentCommandHighlight.getCommandNr() == pCommandNr) {
			if (fMinimumCommandNr > pCommandNr) {
				fMinimumCommandNr = pCommandNr;
			}
			int logOffset = fLogTextPane.getChatLogDocument().getEndPosition().getOffset() - 1;
			fCurrentCommandHighlight.setEndPosition(logOffset);
			fCommandHighlightAreaByCommandNr.put(fCurrentCommandHighlight.getCommandNr(), fCurrentCommandHighlight);
		}
	}

	public void mouseMoved(MouseEvent pMouseEvent) {
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);
	}

	public void mouseDragged(MouseEvent pMouseEvent) {
		getClient().getUserInterface().getMouseEntropySource().reportMousePosition(pMouseEvent);
	}

	public void detachLogDocument() {
		uiDispatcher.runOnUiThreadAndWait(() -> {
			fLogTextPane.detachDocument();
			fCommandHighlightAreaByCommandNr.clear();
		});
	}

	public void attachLogDocument() {
		uiDispatcher.runOnUiThreadAndWait(fLogTextPane::attachDocument);
	}

	public boolean hasCommandHighlight(int pCommandNr) {
		CommandHighlightArea highlightArea = fCommandHighlightAreaByCommandNr.get(pCommandNr);
		return ((highlightArea != null) && ((highlightArea.getEndPosition() - highlightArea.getStartPosition()) > 0));
	}

	public boolean highlightCommand(int pCommandNr, boolean pShowEnd) {
		CommandHighlightArea highlightArea = fCommandHighlightAreaByCommandNr.get(pCommandNr);
		boolean highlightShown = ((highlightArea != null)
			&& ((highlightArea.getEndPosition() - highlightArea.getStartPosition()) > 0));
		if (highlightShown) {
			try {
				((CommandHighlighter) fLogTextPane.getHighlighter()).changeHighlight(highlightArea.getStartPosition(),
					highlightArea.getEndPosition());
				if (pShowEnd) {
					fLogTextPane.setCaretPosition(highlightArea.getEndPosition());
				} else {
					fLogTextPane.setCaretPosition(Math.max(highlightArea.getStartPosition() - 1, 0));
				}
			} catch (BadLocationException ignored) {
			}
		}
		return highlightShown;
	}

	public int findCommandNr(int pPosition) {
		int commandNr = -1;
		CommandHighlightArea[] highlights = fCommandHighlightAreaByCommandNr.values()
			.toArray(new CommandHighlightArea[0]);
		for (CommandHighlightArea highlight : highlights) {
			if ((pPosition >= highlight.getStartPosition()) && (pPosition <= highlight.getEndPosition())) {
				commandNr = highlight.getCommandNr();
				break;
			}
		}
		return commandNr;
	}

	public void hideHighlight() {
		try {
			((CommandHighlighter) fLogTextPane.getHighlighter()).changeHighlight(0, 0);
		} catch (BadLocationException ignored) {
		}
	}

	public int getMinimumCommandNr() {
		return fMinimumCommandNr;
	}

	public void mousePressedForReplay(int pPosition) {
		ClientReplayer replayer = getClient().getReplayer();
		int commandNr = findCommandNr(pPosition);
		if (commandNr > 0) {
			replayer.replayToCommand(commandNr);
		}
	}

	public void enableReplay(boolean pEnabled) {
		if (pEnabled) {
			fLogTextPane.addReplayMouseListener(this);
		} else {
			fLogTextPane.removeReplayMouseListener();
		}
	}

	public ChatLogScrollPane getLogScrollPane() {
		return fLogScrollPane;
	}
}
