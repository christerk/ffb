package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.dialog.AddressedDialogParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.UtilServerSteps;

/**
 * Finds out which team is asked by the dialog the game is currently waiting for.
 * <p>
 * Dialogs that are no {@link AddressedDialogParameter} do not know their addressee, so steps showing them have to check
 * the sender of the answer themselves.
 */
public class DialogAddresseeService {

	/**
	 * @return the team that has to answer the current dialog, null if there is no dialog or its addressee is unknown
	 */
	public Team findAddressee(Game game) {
		IDialogParameter dialogParameter = game.getDialogParameter();
		return dialogParameter instanceof AddressedDialogParameter
			? ((AddressedDialogParameter) dialogParameter).findAddressee(game)
			: null;
	}

	/**
	 * @return true if the command is sent by the coach who has to answer the current dialog, false for any other sender
	 * and if there is no known addressee
	 */
	public boolean isFromAddressee(GameState gameState, ReceivedCommand receivedCommand) {
		Game game = gameState.getGame();
		Team addressee = findAddressee(game);
		if (addressee == null) {
			return false;
		}
		return addressee == game.getTeamHome()
			? UtilServerSteps.checkCommandIsFromHomePlayer(gameState, receivedCommand)
			: UtilServerSteps.checkCommandIsFromAwayPlayer(gameState, receivedCommand);
	}
}
