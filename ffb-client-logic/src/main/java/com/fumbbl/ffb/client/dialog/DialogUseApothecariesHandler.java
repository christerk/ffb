package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.SeriousInjury;
import com.fumbbl.ffb.StatusType;
import com.fumbbl.ffb.bb2020.InjuryDescription;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.dialog.DialogUseApothecariesParameter;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.util.StringTool;

import java.util.Collections;
import java.util.List;

public class DialogUseApothecariesHandler extends DialogHandler {

	public DialogUseApothecariesHandler(FantasyFootballClient pClient) {
		super(pClient);
	}

	public void showDialog() {

		Game game = getClient().getGame();

		DialogUseApothecariesParameter dialogParameter = (DialogUseApothecariesParameter) game.getDialogParameter();
		if (dialogParameter != null) {

			if ((ClientMode.PLAYER == getClient().getMode())
				&& game.getTeamHome().getId().equals(dialogParameter.getTeamId())) {

				if (dialogParameter.getInjuryDescriptions().size() == 1) {
					InjuryDescription description = dialogParameter.getInjuryDescriptions().get(0);
					DialogUseApothecaryParameter parameter = new DialogUseApothecaryParameter(description.getPlayerId(),
						description.getPlayerState(), description.getSeriousInjury(), description.getApothecaryTypes(),
						description.getKnockoutReserveInducement());
					if (parameter.getKnockoutReserveInducement() != null) {
						setDialog(new DialogUseApothecaryOrPastries(getClient(), parameter));
					} else {
						setDialog(DialogUseApothecary.create(getClient(), parameter));
					}

				} else {
					setDialog(new DialogUseApothecaries(getClient(), dialogParameter));
				}

				getDialog().showDialog(this);

			} else {
				showStatus("Apothecary", "Waiting for coach to use Apothecaries.", StatusType.WAITING);
			}
		}
	}

	public void dialogClosed(IDialog pDialog) {
		hideDialog();

		Game game = getClient().getGame();
		DialogUseApothecariesParameter dialogParameter = (DialogUseApothecariesParameter) game.getDialogParameter();
		List<InjuryDescription> allInjuries = dialogParameter.getInjuryDescriptions();

		String playerId = null;
		ApothecaryType apothecaryType = null;
		SeriousInjury seriousInjury = null;
		PlayerState playerState = null;

		InducementType knockoutReserveInducement = null;

		if (pDialog instanceof DialogUseApothecaryOrPastries) {
			DialogUseApothecaryOrPastries dialog = (DialogUseApothecaryOrPastries) pDialog;
			InjuryDescription injuryDescription = allInjuries.get(0);
			if (dialog.isPastriesChosen()) {
				playerId = injuryDescription.getPlayerId();
				knockoutReserveInducement = injuryDescription.getKnockoutReserveInducement();
			} else if (dialog.getApothecaryType() != null) {
				playerId = injuryDescription.getPlayerId();
				apothecaryType = dialog.getApothecaryType();
				seriousInjury = injuryDescription.getSeriousInjury();
			}
			playerState = injuryDescription.getPlayerState();
		} else if (testDialogHasId(pDialog, DialogId.USE_APOTHECARY)) {
			DialogUseApothecary dialog = (DialogUseApothecary) pDialog;
			InjuryDescription injuryDescription = allInjuries.get(0);
			if (dialog.isChoiceOne()) {
				playerId = injuryDescription.getPlayerId();
				apothecaryType = injuryDescription.getApothecaryTypes().get(0);
				seriousInjury = injuryDescription.getSeriousInjury();
			} else if (dialog.isChoiceTwo()) {
				playerId = injuryDescription.getPlayerId();
				apothecaryType = injuryDescription.getApothecaryTypes().get(1);
				seriousInjury = injuryDescription.getSeriousInjury();
			}
			playerState = injuryDescription.getPlayerState();
		} else if (testDialogHasId(pDialog, DialogId.USE_APOTHECARIES)) {
			DialogUseApothecaries useApothecaries = (DialogUseApothecaries) pDialog;
			playerId = useApothecaries.getSelectedPlayer();
			apothecaryType = useApothecaries.getApothecaryType();
			seriousInjury = useApothecaries.getSeriousInjury();
			playerState = useApothecaries.getSelectedPlayerState();
			knockoutReserveInducement = useApothecaries.getKnockoutReserveInducement();
		}
		if (StringTool.isProvided(playerId) && (knockoutReserveInducement != null)) {
			getClient().getCommunication().sendUseInducement(knockoutReserveInducement, new String[]{playerId});
		} else if (StringTool.isProvided(playerId)) {
			getClient().getCommunication().sendUseApothecary(playerId, true, apothecaryType, seriousInjury, playerState);
		} else {
			getClient().getCommunication().sendUseApothecaries(Collections.emptyList());
		}
	}

}
