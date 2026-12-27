package com.fumbbl.ffb.dialog;

import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;

/**
 * A dialog that has to be answered by the team of the player it carries.
 */
public interface PlayerDialogParameter extends AddressedDialogParameter {

	String getPlayerId();

	@Override
	default Team findAddressee(Game game) {
		return game.findTeam(game.getPlayerById(getPlayerId()));
	}
}
