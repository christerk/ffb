package com.fumbbl.ffb.server.util;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.GameStatus;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameCache;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.SessionManager;
import com.fumbbl.ffb.util.ArrayTool;
import org.eclipse.jetty.websocket.api.Session;

import java.util.ArrayList;
import java.util.List;

/**
 * Removes a session from its game and does the bookkeeping for the coach leaving.
 */
public class SessionRemovalService {

	/**
	 * Unregisters the session and informs the remaining clients about the leaving coach. The turn timer is stopped when a
	 * player leaves and an active game is paused when a team is left without its coach. The game itself is not closed,
	 * even if no session is left.
	 *
	 * @return the game the session was part of, null if it was not part of a cached game
	 */
	public GameState removeSession(FantasyFootballServer server, Session session) {
		SessionManager sessionManager = server.getSessionManager();
		String coach = sessionManager.getCoachForSession(session);
		ClientMode mode = sessionManager.getModeForSession(session);
		long gameId = sessionManager.getGameIdForSession(session);
		boolean isAdmin = sessionManager.isSessionAdmin(session);
		sessionManager.removeSession(session);

		GameCache gameCache = server.getGameCache();
		GameState gameState = gameCache.getGameStateById(gameId);
		if (gameState == null) {
			return null;
		}

		Session[] sessions = sessionManager.getSessionsForGameId(gameId);
		List<String> spectators = new ArrayList<>();
		for (Session remainingSession : sessions) {
			if ((sessionManager.getModeForSession(remainingSession) == ClientMode.SPECTATOR)
				&& !sessionManager.isSessionAdmin(remainingSession)) {
				spectators.add(sessionManager.getCoachForSession(remainingSession));
			}
		}

		// stop timer whenever a player drops out
		if (ClientMode.PLAYER == mode) {
			long currentTimeMillis = System.currentTimeMillis();
			UtilServerTimer.syncTime(gameState, currentTimeMillis);
			UtilServerTimer.stopTurnTimer(gameState, currentTimeMillis);
		}

		if ((GameStatus.ACTIVE == gameState.getStatus())
			&& ((sessionManager.getSessionOfHomeCoach(gameId) == null)
			|| (sessionManager.getSessionOfAwayCoach(gameId) == null))) {
			gameState.setStatus(GameStatus.PAUSED);
			gameCache.queueDbUpdate(gameState, true);
			gameState.fetchChanges(); // remove all changes from queue
		}

		boolean hideLeaveCommand = (mode == ClientMode.SPECTATOR) && isAdmin;
		if (!hideLeaveCommand && ArrayTool.isProvided(sessions)) {
			server.getCommunication().sendLeave(sessions, coach, mode, spectators);
		}

		return gameState;
	}
}
