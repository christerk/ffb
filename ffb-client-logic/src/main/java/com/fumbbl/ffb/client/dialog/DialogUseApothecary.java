package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.IIconProperty;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.report.bb2025.ReportBretonnianPastriesRoll;

import java.util.List;

/**
 * @author Kalimar
 */
public class DialogUseApothecary extends DialogThreeWayChoice {

	private static final int PASTRIES_MNEMONIC = 'B';

	private final DialogUseApothecaryParameter fDialogParameter;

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

	/**
	 * Offers the knockout reserve inducement (Bretonnian Pastries) after the apothecaries, which can be none.
	 */
	private DialogUseApothecary(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter,
		String choiceOneText, int choiceOneMnemonic, String choiceTwoText, int choiceTwoMnemonic, String extraChoiceText,
		int extraChoiceMnemonic) {
		super(pClient, "Use Apothecary", createMessages(pClient, pDialogParameter), IIconProperty.RESOURCE_APOTHECARY,
			choiceOneText, choiceOneMnemonic, choiceTwoText, choiceTwoMnemonic, extraChoiceText, extraChoiceMnemonic,
			"None", 'N', null, null);
		fDialogParameter = pDialogParameter;
	}

	public static DialogUseApothecary create(FantasyFootballClient pClient, DialogUseApothecaryParameter pDialogParameter) {
		List<ApothecaryType> types = pDialogParameter.getApothecaryTypes();
		InducementType pastries = pDialogParameter.getKnockoutReserveInducement();
		if (pastries != null) {
			String pastriesText = pastries.getDescription();
			if (types.isEmpty()) {
				return new DialogUseApothecary(pClient, pDialogParameter, pastriesText, PASTRIES_MNEMONIC, null, 0, null, 0);
			}
			if (types.size() == 1) {
				return new DialogUseApothecary(pClient, pDialogParameter, types.get(0).getName(),
					types.get(0).getName().charAt(0), pastriesText, PASTRIES_MNEMONIC, null, 0);
			}
			return new DialogUseApothecary(pClient, pDialogParameter, types.get(0).getName(),
				types.get(0).getName().charAt(0), types.get(1).getName(), types.get(1).getName().charAt(0), pastriesText,
				PASTRIES_MNEMONIC);
		}
		if (types.size() < 2) {
			return new DialogUseApothecary(pClient, pDialogParameter);
		}
		return new DialogUseApothecary(pClient, pDialogParameter, types.get(0), types.get(1));
	}

	/**
	 * @return true if the knockout reserve inducement was chosen instead of an apothecary
	 */
	public boolean isPastriesChosen() {
		if (fDialogParameter.getKnockoutReserveInducement() == null) {
			return false;
		}
		switch (fDialogParameter.getApothecaryTypes().size()) {
			case 0:
				return isChoiceOne();
			case 1:
				return isChoiceTwo();
			default:
				return isExtraChoice();
		}
	}

	/**
	 * @return true if an apothecary was chosen
	 */
	public boolean isApothecaryUsed() {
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
