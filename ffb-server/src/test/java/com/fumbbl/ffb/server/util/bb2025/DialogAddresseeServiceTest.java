package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.ReRollOptions;
import com.fumbbl.ffb.dialog.DialogBlockRollPropertiesParameter;
import com.fumbbl.ffb.dialog.DialogBribesParameter;
import com.fumbbl.ffb.dialog.DialogFollowupChoiceParameter;
import com.fumbbl.ffb.dialog.DialogReRollRegenerationMultipleParameter;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.SessionManager;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogAddresseeServiceTest {

	private final DialogAddresseeService service = new DialogAddresseeService();
	private final GameState gameState = mock(GameState.class);
	private final Game game = mock(Game.class);
	private final Team home = mock(Team.class);
	private final Team away = mock(Team.class);
	private final Session homeSession = mock(Session.class);
	private final Session awaySession = mock(Session.class);
	private final Session spectatorSession = mock(Session.class);

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		SessionManager sessionManager = mock(SessionManager.class);
		Player<?> awayPlayer = mock(Player.class);
		when(gameState.getId()).thenReturn(1L);
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getSessionManager()).thenReturn(sessionManager);
		when(sessionManager.getSessionOfHomeCoach(1L)).thenReturn(homeSession);
		when(sessionManager.getSessionOfAwayCoach(1L)).thenReturn(awaySession);
		when(game.getTeamHome()).thenReturn(home);
		when(game.getTeamAway()).thenReturn(away);
		when(game.getTeamById("home")).thenReturn(home);
		when(game.getTeamById("away")).thenReturn(away);
		doReturn(awayPlayer).when(game).getPlayerById("awayPlayer");
		when(game.findTeam(awayPlayer)).thenReturn(away);
	}

	@Test
	void teamOfTheDialogIsAsked() {
		show(new DialogBribesParameter("home", 1));

		assertAskedIsOnly(home, homeSession);
	}

	@Test
	void choosingTeamIsAsked() {
		show(new DialogBlockRollPropertiesParameter("away", -2, new int[]{1, 2}, Collections.emptyList(),
			Collections.emptyMap()));

		assertAskedIsOnly(away, awaySession);
	}

	@Test
	void teamOfThePlayerIsAsked() {
		show(new DialogSkillUseParameter("awayPlayer", null, 0));

		assertAskedIsOnly(away, awaySession);
	}

	@Test
	void teamOfThePlayersIsAskedForRegeneration() {
		List<ReRollOptions> reRollOptions = Collections.emptyList();
		show(new DialogReRollRegenerationMultipleParameter(Collections.singletonList("awayPlayer"), reRollOptions));

		assertAskedIsOnly(away, awaySession);
	}

	@Test
	void nobodyIsAskedWithoutDialog() {
		assertAskedIsOnly(null, null);
	}

	@Test
	void addresseeOfDialogWithoutTeamAndPlayerIsUnknown() {
		show(new DialogFollowupChoiceParameter());

		assertAskedIsOnly(null, null);
	}

	@Test
	void addresseeIsUnknownForUnknownPlayer() {
		show(new DialogSkillUseParameter("unknown", null, 0));

		assertAskedIsOnly(null, null);
	}

	private void show(IDialogParameter dialogParameter) {
		when(game.getDialogParameter()).thenReturn(dialogParameter);
	}

	private void assertAskedIsOnly(Team team, Session session) {
		if (team == null) {
			assertNull(service.findAddressee(game));
		} else {
			assertEquals(team, service.findAddressee(game));
			assertTrue(service.isFromAddressee(gameState, new ReceivedCommand(null, session)));
		}
		for (Session other : new Session[]{homeSession, awaySession, spectatorSession}) {
			if (other != session) {
				assertFalse(service.isFromAddressee(gameState, new ReceivedCommand(null, other)));
			}
		}
	}
}
