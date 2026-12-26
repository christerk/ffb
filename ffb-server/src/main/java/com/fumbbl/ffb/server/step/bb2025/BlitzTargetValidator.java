package com.fumbbl.ffb.server.step.bb2025;

import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.TargetSelectionState;
import com.fumbbl.ffb.net.commands.ClientCommandBlock;
import com.fumbbl.ffb.server.GameState;

/**
 * Validates that a block command sent during a blitz names the declared blitz target as the defender. Without a target
 * selection there is nothing to compare to, e.g. for regular blocks, Kick 'Em or Putrid Regurgitation.
 */
public class BlitzTargetValidator {

	public boolean isValid(GameState gameState, ClientCommandBlock blockCommand) {
		Game game = gameState.getGame();
		TargetSelectionState targetSelectionState = game.getFieldModel().getTargetSelectionState();
		return targetSelectionState == null
			// the second chainsaw attack has to be made against a different opponent, the selection is still present then
			|| game.getActingPlayer().getPlayerAction() == PlayerAction.MAXIMUM_CARNAGE
			|| blockCommand.getDefenderId() != null
			&& blockCommand.getDefenderId().equals(targetSelectionState.getSelectedPlayerId());
	}
}
