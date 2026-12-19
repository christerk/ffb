package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.IconCache;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.client.ui.swing.ScalableIcon;
import com.fumbbl.ffb.dialog.DialogId;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

/**
 * 
 * @author Kalimar
 */
public class DialogCoinChoice extends Dialog implements ActionListener, KeyListener {

	private final JButton fButtonHeads;
	private boolean fChoiceHeads;

	public DialogCoinChoice(FantasyFootballClient pClient) {

		super(pClient, "Coin Throw", false);

		getContentPane().setLayout(new BoxLayout(getContentPane(), BoxLayout.Y_AXIS));

		JPanel panelButtons = new JPanel();
		panelButtons.setLayout(new FlowLayout(FlowLayout.CENTER));

		IconCache iconCache = getClient().getUserInterface().getIconCache();
		ScalableIcon iconHeads = iconCache.getScalableIconByProperty(IIconProperty.GAME_COIN_HEADS, dimensionProvider());
		fButtonHeads = new JButton(dimensionProvider(), iconHeads);
		fButtonHeads.addActionListener(this);
		fButtonHeads.addKeyListener(this);
		panelButtons.add(fButtonHeads);

		ScalableIcon iconTails = iconCache.getScalableIconByProperty(IIconProperty.GAME_COIN_TAILS, dimensionProvider());
		JButton fButtonTails = new JButton(dimensionProvider(), iconTails);
		fButtonTails.addActionListener(this);
		fButtonTails.addKeyListener(this);
		panelButtons.add(fButtonTails);

		JPanel panelText = new JPanel();
		panelText.setLayout(new FlowLayout(FlowLayout.CENTER));
		JLabel label = new JLabel(dimensionProvider(), "Heads or Tails?");
		label.setReferenceFont(label.getReferenceFont().deriveFont(Font.BOLD));
		panelText.add(label);

		getContentPane().add(panelButtons);
		getContentPane().add(panelText);

		pack();
		positionDialog();

	}

	public void actionPerformed(ActionEvent pActionEvent) {
		fChoiceHeads = (pActionEvent.getSource() == fButtonHeads);
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	public boolean isChoiceHeads() {
		return fChoiceHeads;
	}

	public DialogId getId() {
		return DialogId.COIN_CHOICE;
	}

	public void keyPressed(KeyEvent pKeyEvent) {
	}

	public void keyReleased(KeyEvent pKeyEvent) {
		boolean keyHandled = true;
		switch (pKeyEvent.getKeyCode()) {
		case KeyEvent.VK_H:
			fChoiceHeads = true;
			break;
		case KeyEvent.VK_T:
			fChoiceHeads = false;
			break;
		default:
			keyHandled = false;
			break;
		}
		if (keyHandled) {
			if (getCloseListener() != null) {
				getCloseListener().dialogClosed(this);
			}
		}
	}

	public void keyTyped(KeyEvent pKeyEvent) {
	}

}
