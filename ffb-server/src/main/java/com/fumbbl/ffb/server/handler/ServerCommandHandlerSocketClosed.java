package com.fumbbl.ffb.server.handler;

import com.fumbbl.ffb.ClientMode;
import com.fumbbl.ffb.model.sketch.Sketch;
import com.fumbbl.ffb.net.NetCommandId;
import com.fumbbl.ffb.net.commands.ServerCommandRemoveSketches;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.ReplayCache;
import com.fumbbl.ffb.server.ReplayState;
import com.fumbbl.ffb.server.ServerSketchManager;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.ReplaySessionManager;
import com.fumbbl.ffb.server.net.ServerCommunication;
import com.fumbbl.ffb.server.util.SessionRemovalService;
import com.fumbbl.ffb.util.ArrayTool;
import org.eclipse.jetty.websocket.api.Session;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 *
 * @author Kalimar
 */
public class ServerCommandHandlerSocketClosed extends ServerCommandHandler {

	protected ServerCommandHandlerSocketClosed(FantasyFootballServer pServer) {
		super(pServer);
	}

	public NetCommandId getId() {
		return NetCommandId.INTERNAL_SERVER_SOCKET_CLOSED;
	}

	public boolean handleCommand(ReceivedCommand pReceivedCommand) {
		getServer().getSketchManager().remove(pReceivedCommand.getSession());
		if (getServer().getReplaySessionManager().has(pReceivedCommand.getSession())) {
			return closeReplaySession(pReceivedCommand);
		} else {
			return closeGameSession(pReceivedCommand);
		}
	}

	public boolean closeGameSession(ReceivedCommand pReceivedCommand) {

		GameState gameState = new SessionRemovalService().removeSession(getServer(), pReceivedCommand.getSession());
		if ((gameState != null)
			&& !ArrayTool.isProvided(getServer().getSessionManager().getSessionsForGameId(gameState.getId()))) {
			getServer().getGameCache().closeGame(gameState.getId());
		}

		return true;

	}

	public boolean closeReplaySession(ReceivedCommand pReceivedCommand) {

		ReplaySessionManager sessionManager = getServer().getReplaySessionManager();
		ReplayCache replayCache = getServer().getReplayCache();
		ServerSketchManager sketchManager = getServer().getSketchManager();

		Session closingSession = pReceivedCommand.getSession();
		try {
			String replayName = sessionManager.replayNameForSession(closingSession);
			Set<Session> sessions = sessionManager.otherSessions(closingSession);
			ReplayState state = replayCache.replayState(replayName);

			if (state != null) {
				if (sessions.isEmpty()) {
					getServer().getReplayCache().closeReplay(replayName);
				} else {
					ServerCommunication communication = getServer().getCommunication();
					List<String> sketchIds = sketchManager.getSketches(closingSession).stream()
							.map(Sketch::getId).collect(Collectors.toList());
					List<String> joinedCoaches = new ArrayList<>();
					for (Session session : sessions) {
						joinedCoaches.add(sessionManager.coach(session));
						communication.sendToReplaySession(session, new ServerCommandRemoveSketches(sessionManager.coach(closingSession), sketchIds));
					}

					String coach = sessionManager.coach(closingSession);
					Session[] sessionsArray = sessions.toArray(new Session[0]);
					communication.sendReplayLeave(sessionsArray, coach, ClientMode.REPLAY, joinedCoaches);

					ReplayState replayState = getServer().getReplayCache().replayState(replayName);
					String futureControllingCoach = sessions.stream().map(sessionManager::coach).filter(sessionCoach ->
						!replayState.isCoachPreventedFromSketching(sessionCoach)).findFirst()
						.orElse(sessionManager.coach(sessionsArray[0]));

					if (sessionManager.transferControl(closingSession, futureControllingCoach)) {
						communication.sendReplayControlChange(replayState, futureControllingCoach);
						if (replayState.isCoachPreventedFromSketching(futureControllingCoach)) {
							communication.sendReplayPreventSketching(replayState, futureControllingCoach, false);
						}
					}
				}
				sketchManager.remove(closingSession);
			}
		} finally {
			// a session that stays registered would be closed over and over again
			sessionManager.removeSession(closingSession);
		}

		return true;

	}

}
