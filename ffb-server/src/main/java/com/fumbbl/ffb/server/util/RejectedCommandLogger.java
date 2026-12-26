package com.fumbbl.ffb.server.util;

import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.IServerLogLevel;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.step.IStep;

/**
 * Logs client commands a step ignores because they are not a legal answer. The sender gets no feedback, so the server
 * log is the only place where such an attempt is visible.
 */
public class RejectedCommandLogger {

	public void log(IStep step, ReceivedCommand receivedCommand, String reason) {
		GameState gameState = step.getGameState();
		String coach = gameState.getServer().getSessionManager().getCoachForSession(receivedCommand.getSession());
		gameState.getServer().getDebugLog().log(IServerLogLevel.WARN, gameState.getId(),
			"Rejected command " + receivedCommand.getId().getName() + " from coach " + coach + " in step "
				+ step.getId().getName() + ": " + reason);
	}
}
