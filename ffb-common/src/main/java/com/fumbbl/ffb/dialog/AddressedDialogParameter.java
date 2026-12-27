package com.fumbbl.ffb.dialog;

import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;

/**
 * A dialog that knows which team has to answer it.
 */
public interface AddressedDialogParameter extends IDialogParameter {

	/**
	 * @return the team that has to answer this dialog, null if it is not part of the game
	 */
	Team findAddressee(Game game);
}
