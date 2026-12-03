package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.client.ui.swing.JLabel;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.report.bb2025.ReportBretonnianPastriesRoll;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Apothecary dialog for a Knocked Out player that also offers the knockout reserve inducement (Bretonnian Pastries),
 * or only that inducement if the coach is not asked about apothecaries.
 */
public class DialogUseApothecaryOrPastries extends Dialog {

	private final DialogUseApothecaryParameter dialogParameter;
	private ApothecaryType apothecaryType;
	private boolean pastriesChosen;

	public DialogUseApothecaryOrPastries(FantasyFootballClient client, DialogUseApothecaryParameter dialogParameter) {
		super(client, dialogParameter.getApothecaryTypes().isEmpty() ? "Use Inducement" : "Use Apothecary", false);
		this.dialogParameter = dialogParameter;

		InducementType pastries = dialogParameter.getKnockoutReserveInducement();
		Player<?> player = client.getGame().getPlayerById(dialogParameter.getPlayerId());
		String injury = dialogParameter.getSeriousInjury() != null ? dialogParameter.getSeriousInjury().getDescription()
			: dialogParameter.getPlayerState().getDescription();

		JPanel textPanel = new JPanel();
		textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
		JLabel injuryLabel = new JLabel(dimensionProvider(), player.getName() + " " + injury);
		injuryLabel.setFont(new Font(injuryLabel.getFont().getName(), Font.BOLD, injuryLabel.getFont().getSize()));
		textPanel.add(injuryLabel);
		textPanel.add(Box.createVerticalStrut(5));
		String question = dialogParameter.getApothecaryTypes().isEmpty()
			? "Do you want to use " + pastries.getDescription() + "?"
			: "Do you want to use your Apothecary or " + pastries.getDescription() + "?";
		textPanel.add(new JLabel(dimensionProvider(), question));
		textPanel.add(new JLabel(dimensionProvider(), pastries.getDescription() + " move the player to Reserves on a "
			+ ReportBretonnianPastriesRoll.MINIMUM_ROLL + "+ on a D6."));

		JPanel infoPanel = new JPanel();
		infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.X_AXIS));
		String iconProperty = dialogParameter.getApothecaryTypes().isEmpty() ? IIconProperty.RESOURCE_PASTRIES
			: IIconProperty.RESOURCE_APOTHECARY;
		BufferedImage icon = getClient().getUserInterface().getIconCache().getIconByProperty(iconProperty,
			dimensionProvider());
		if (icon != null) {
			infoPanel.add(new JLabel(dimensionProvider(), new ImageIcon(icon)));
			infoPanel.add(Box.createHorizontalStrut(5));
		}
		infoPanel.add(textPanel);
		infoPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

		JPanel buttonPanel = new JPanel();
		buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.X_AXIS));
		for (ApothecaryType type : dialogParameter.getApothecaryTypes()) {
			buttonPanel.add(createButton(type.getName(), type.getName().charAt(0), () -> apothecaryType = type));
			buttonPanel.add(Box.createHorizontalStrut(5));
		}
		buttonPanel.add(createButton(pastries.getDescription(), 'B', () -> pastriesChosen = true));
		buttonPanel.add(Box.createHorizontalStrut(5));
		buttonPanel.add(createButton("None", 'N', () -> {
		}));
		buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));

		getContentPane().setLayout(new BoxLayout(getContentPane(), BoxLayout.Y_AXIS));
		getContentPane().add(infoPanel);
		getContentPane().add(buttonPanel);

		pack();
		setLocationToCenter();
	}

	private JButton createButton(String text, char mnemonic, Runnable choice) {
		JButton button = new JButton(dimensionProvider(), text);
		button.setMnemonic(mnemonic);
		button.addActionListener(e -> choose(choice));
		addKeyListener(new PressedKeyListener(mnemonic) {
			@Override
			protected void handleKey() {
				choose(choice);
			}
		});
		return button;
	}

	private void choose(Runnable choice) {
		choice.run();
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	public DialogId getId() {
		return DialogId.USE_APOTHECARY;
	}

	public DialogUseApothecaryParameter getDialogParameter() {
		return dialogParameter;
	}

	/**
	 * @return the apothecary chosen, null if none was chosen
	 */
	public ApothecaryType getApothecaryType() {
		return apothecaryType;
	}

	public boolean isPastriesChosen() {
		return pastriesChosen;
	}

}
