package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.ui.swing.JButton;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.report.bb2025.ReportBretonnianPastriesRoll;

import javax.swing.Box;
import javax.swing.JPanel;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * @author Kalimar
 */
public class DialogUseApothecary extends DialogThreeWayChoice {

	private static final int PASTRIES_MNEMONIC = 'B';

	private final DialogUseApothecaryParameter fDialogParameter;
	private JButton pastriesButton;
	private boolean pastriesChosen;

	private DialogUseApothecary(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter) {
		super(pClient, "Use Apothecary", createMessages(pClient, pDialogParameter), IIconProperty.RESOURCE_APOTHECARY);
		fDialogParameter = pDialogParameter;
	}

	private DialogUseApothecary(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter, ApothecaryType type1, ApothecaryType type2) {
		super(pClient, "Use Apothecary", createMessages(pClient, pDialogParameter), IIconProperty.RESOURCE_APOTHECARY,
			type1.getName(), type1.getName().charAt(0), type2.getName(), type2.getName().charAt(0), "None", 'N',
			null, null);
		fDialogParameter = pDialogParameter;
	}

	public static DialogUseApothecary create(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter) {
		List<ApothecaryType> types = pDialogParameter.getApothecaryTypes();
		DialogUseApothecary dialog;
		if (pDialogParameter.getKnockoutReserveInducement() != null && types.size() == 1) {
			// name the apothecary on its button, Yes would be unclear next to the pastries
			dialog = new DialogUseApothecary(pClient, pDialogParameter, types.get(0).getName(),
				types.get(0).getName().charAt(0));
		} else if (pDialogParameter.getKnockoutReserveInducement() != null && types.isEmpty()) {
			dialog = new DialogUseApothecary(pClient, pDialogParameter, null, 0);
		} else if (types.size() < 2) {
			dialog = new DialogUseApothecary(pClient, pDialogParameter);
		} else {
			dialog = new DialogUseApothecary(pClient, pDialogParameter, types.get(0), types.get(1));
		}
		dialog.addPastriesButton();
		return dialog;
	}

	/**
	 * @param apothecaryText text of the button for the only apothecary type, null if the dialog offers the pastries
	 *                       on their own
	 */
	private DialogUseApothecary(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter,
		String apothecaryText, int apothecaryMnemonic) {
		super(pClient, "Use Apothecary", createMessages(pClient, pDialogParameter), IIconProperty.RESOURCE_APOTHECARY,
			apothecaryText != null ? apothecaryText : pDialogParameter.getKnockoutReserveInducement().getDescription(),
			apothecaryText != null ? apothecaryMnemonic : PASTRIES_MNEMONIC, "None", 'N');
		fDialogParameter = pDialogParameter;
	}

	/**
	 * Adds a button for the knockout reserve inducement (Bretonnian Pastries) before None, unless the dialog offers
	 * no pastries or they are its first choice already.
	 */
	private void addPastriesButton() {
		InducementType pastries = fDialogParameter.getKnockoutReserveInducement();
		if ((pastries == null) || fDialogParameter.getApothecaryTypes().isEmpty()) {
			return;
		}
		pastriesButton = new JButton(dimensionProvider(), pastries.getDescription());
		pastriesButton.addActionListener(this);
		pastriesButton.addKeyListener(this);
		pastriesButton.setMnemonic(PASTRIES_MNEMONIC);
		JPanel buttonPanel = getButtonPanel();
		int noneIndex = buttonPanel.getComponentCount() - 1;
		buttonPanel.add(pastriesButton, noneIndex);
		buttonPanel.add(Box.createHorizontalStrut(5), noneIndex + 1);
		pack();
		setLocationToCenter();
	}

	@Override
	public void actionPerformed(ActionEvent actionEvent) {
		pastriesChosen = (pastriesButton != null) && (actionEvent.getSource() == pastriesButton);
		super.actionPerformed(actionEvent);
	}

	@Override
	public void keyReleased(KeyEvent keyEvent) {
		if ((pastriesButton != null) && (keyEvent.getKeyCode() == PASTRIES_MNEMONIC)) {
			pastriesChosen = true;
			if (getCloseListener() != null) {
				getCloseListener().dialogClosed(this);
			}
		} else {
			pastriesChosen = false;
			super.keyReleased(keyEvent);
		}
	}

	/**
	 * @return true if the knockout reserve inducement was chosen instead of an apothecary
	 */
	public boolean isPastriesChosen() {
		if (fDialogParameter.getKnockoutReserveInducement() == null) {
			return false;
		}
		// offered on their own, the pastries are the first choice
		return fDialogParameter.getApothecaryTypes().isEmpty() ? isChoiceOne() : pastriesChosen;
	}

	/**
	 * @return true if an apothecary was chosen
	 */
	public boolean isApothecaryUsed() {
		if (isPastriesChosen()) {
			return false;
		}
		if (fDialogParameter.getKnockoutReserveInducement() == null) {
			return isChoiceOne() || isChoiceTwo();
		}
		return getChosenApothecaryType() != null;
	}

	/**
	 * @return the apothecary chosen, null if none was chosen or the dialog named no apothecary types
	 */
	public ApothecaryType getChosenApothecaryType() {
		List<ApothecaryType> types = fDialogParameter.getApothecaryTypes();
		if (isPastriesChosen()) {
			return null;
		}
		if (isChoiceOne() && !types.isEmpty()) {
			return types.get(0);
		}
		if (isChoiceTwo() && (types.size() > 1)) {
			return types.get(1);
		}
		return null;
	}

	public DialogId getId() {
		return DialogId.USE_APOTHECARY;
	}

	public String getPlayerId() {
		return fDialogParameter.getPlayerId();
	}

	private static String[] createMessages(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter) {
		String[] messages = new String[0];
		if ((pClient != null) && (pDialogParameter != null)) {
			Game game = pClient.getGame();
			Player<?> player = game.getPlayerById(pDialogParameter.getPlayerId());
			messages = new String[2];
			StringBuilder injuryMessage = new StringBuilder();
			injuryMessage.append(player.getName()).append(" ");
			if (pDialogParameter.getSeriousInjury() != null) {
				injuryMessage.append(pDialogParameter.getSeriousInjury().getDescription());
			} else {
				injuryMessage.append(pDialogParameter.getPlayerState().getDescription());
			}
			messages[0] = injuryMessage.toString();
			InducementType pastries = pDialogParameter.getKnockoutReserveInducement();
			if (pastries == null) {
				String description = pDialogParameter.getApothecaryTypes().size() == 1 ? " (" + pDialogParameter.getApothecaryTypes().get(0).getName() + ")" : "";
				messages[1] = "Do you want to use your Apothecary" + description + "?";
			} else {
				String pastriesDescription = pastries.getDescription() + " (" + ReportBretonnianPastriesRoll.MINIMUM_ROLL
					+ "+ on a D6 to move the player to Reserves)";
				messages[1] = pDialogParameter.getApothecaryTypes().isEmpty()
					? "Do you want to use " + pastriesDescription + "?"
					: "Do you want to use your Apothecary or " + pastriesDescription + "?";
			}
		}
		return messages;
	}

	public DialogUseApothecaryParameter getDialogParameter() {
		return fDialogParameter;
	}

}
