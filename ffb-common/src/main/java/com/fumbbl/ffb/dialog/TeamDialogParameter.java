package com.fumbbl.ffb.dialog;

import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Team;

/**
 * A dialog that has to be answered by the team it carries.
 */
public interface TeamDialogParameter extends AddressedDialogParameter {

	String getTeamId();

	@Override
	default Team findAddressee(Game game) {
		return game.getTeamById(getTeamId());
	}
}
