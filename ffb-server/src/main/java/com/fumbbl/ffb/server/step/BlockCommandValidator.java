package com.fumbbl.ffb.server.step;

import com.fumbbl.ffb.net.commands.ClientCommandBlock;
import com.fumbbl.ffb.server.GameState;

/**
 * Validates block commands, so that a step only accepts a command that comes from the acting player and does not
 * name the acting player as the defender. A player can never block itself, such a command can only come from a
 * client bug and would otherwise lead into a block roll against the attacker.
 */
public class BlockCommandValidator {

	public boolean isValid(GameState gameState, ClientCommandBlock blockCommand) {
		return UtilServerSteps.checkCommandWithActingPlayer(gameState, blockCommand)
			&& !blockCommand.getActingPlayerId().equals(blockCommand.getDefenderId());
	}
}
