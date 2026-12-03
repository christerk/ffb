package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.StatusType;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.dialog.DialogUseApothecaryParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;

/**
 *
 * @author Kalimar
 */
public class DialogUseApothecaryHandler extends DialogHandler {

	public DialogUseApothecaryHandler(FantasyFootballClient pClient) {
		super(pClient);
	}

	public void showDialog() {

		Game game = getClient().getGame();
		DialogUseApothecaryParameter dialogUseApothecaryParameter = (DialogUseApothecaryParameter) game
				.getDialogParameter();

		if (dialogUseApothecaryParameter != null) {

			Player<?> player = game.getPlayerById(dialogUseApothecaryParameter.getPlayerId());

			if ((ClientMode.PLAYER == getClient().getMode()) && getClient().getGame().getTeamHome().hasPlayer(player)) {
				if (dialogUseApothecaryParameter.getKnockoutReserveInducement() != null) {
					setDialog(new DialogUseApothecaryOrPastries(getClient(), dialogUseApothecaryParameter));
				} else {
					setDialog(DialogUseApothecary.create(getClient(), dialogUseApothecaryParameter));
				}
				getDialog().showDialog(this);

			} else {
				showStatus("Apothecary", "Waiting for coach to use Apothecary.", StatusType.WAITING);
			}

		}

	}

	public void dialogClosed(IDialog pDialog) {
		hideDialog();
		if (pDialog instanceof DialogUseApothecaryOrPastries) {
			DialogUseApothecaryOrPastries dialog = (DialogUseApothecaryOrPastries) pDialog;
			DialogUseApothecaryParameter parameter = dialog.getDialogParameter();
			if (dialog.isPastriesChosen()) {
				getClient().getCommunication().sendUseInducement(parameter.getKnockoutReserveInducement(),
					new String[]{parameter.getPlayerId()});
			} else {
				getClient().getCommunication().sendUseApothecary(parameter.getPlayerId(), dialog.getApothecaryType() != null,
					dialog.getApothecaryType(), null);
			}
		} else if (testDialogHasId(pDialog, DialogId.USE_APOTHECARY)) {
			DialogUseApothecary apothecaryDialog = (DialogUseApothecary) pDialog;
			DialogUseApothecaryParameter parameter = apothecaryDialog.getDialogParameter();
			ApothecaryType apothecaryType = null;
			boolean used = false;
			if (apothecaryDialog.isChoiceOne()) {
				if (!parameter.getApothecaryTypes().isEmpty()) {
					apothecaryType = parameter.getApothecaryTypes().get(0);
				}
				used = true;
			} else if (apothecaryDialog.isChoiceTwo()) {
				if (!parameter.getApothecaryTypes().isEmpty()) {
					apothecaryType = parameter.getApothecaryTypes().get(1);
				}
				used = true;
			}

			getClient().getCommunication().sendUseApothecary(apothecaryDialog.getPlayerId(), used, apothecaryType, null);
		}
	}

}
