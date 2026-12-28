package com.fumbbl.ffb.server.util.bb2025;

import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.PlayerChoiceMode;
import com.fumbbl.ffb.dialog.DialogBribesParameter;
import com.fumbbl.ffb.dialog.DialogPlayerChoiceParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.net.commands.ClientCommandPlayerChoice;
import com.fumbbl.ffb.server.FantasyFootballServer;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.net.ReceivedCommand;
import com.fumbbl.ffb.server.net.SessionManager;

import org.eclipse.jetty.websocket.api.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OfferedPlayerChoiceServiceTest {

	private static final PlayerChoiceMode MODE = PlayerChoiceMode.FEED;
	private static final Optional<List<String>> REJECTED = Optional.empty();

	private final OfferedPlayerChoiceService service = new OfferedPlayerChoiceService();
	private final GameState gameState = mock(GameState.class);
	private final Game game = mock(Game.class);
	private final Session homeSession = mock(Session.class);
	private final Session awaySession = mock(Session.class);

	@BeforeEach
	void setUp() {
		FantasyFootballServer server = mock(FantasyFootballServer.class);
		SessionManager sessionManager = mock(SessionManager.class);
		Team home = mock(Team.class);
		when(gameState.getId()).thenReturn(1L);
		when(gameState.getGame()).thenReturn(game);
		when(gameState.getServer()).thenReturn(server);
		when(server.getSessionManager()).thenReturn(sessionManager);
		when(sessionManager.getSessionOfHomeCoach(1L)).thenReturn(homeSession);
		when(sessionManager.getSessionOfAwayCoach(1L)).thenReturn(awaySession);
		when(game.getTeamHome()).thenReturn(home);
		when(game.getTeamById("home")).thenReturn(home);
		show(dialog(1, 2));
	}

	@Test
	void offeredPlayersAreSelected() {
		assertEquals(Optional.of(Arrays.asList("c", "a")), select(homeSession, MODE, "c", "a"));
	}

	@Test
	void noPlayerCanBeSelectedIfTheChoiceIsOptional() {
		show(dialog(0, 1));

		assertEquals(Optional.of(Collections.emptyList()), select(homeSession, MODE));
	}

	@Test
	void selectionOfTheOpponentIsRejected() {
		assertEquals(REJECTED, select(awaySession, MODE, "a"));
	}

	@Test
	void selectionIsRejectedWithoutPlayerChoiceDialog() {
		show(null);
		assertEquals(REJECTED, select(homeSession, MODE, "a"));

		show(new DialogBribesParameter("home", 1));
		assertEquals(REJECTED, select(homeSession, MODE, "a"));
	}

	@Test
	void selectionForAnotherModeIsRejected() {
		assertEquals(REJECTED, select(homeSession, PlayerChoiceMode.TENTACLES, "a"));

		show(new DialogPlayerChoiceParameter("home", PlayerChoiceMode.TENTACLES, new String[]{"a"}, null, 1, 0));
		assertEquals(REJECTED, select(homeSession, MODE, "a"));
	}

	@Test
	void playerThatIsNotOfferedIsRejected() {
		assertEquals(REJECTED, select(homeSession, MODE, "a", "x"));
	}

	@Test
	void repeatedPlayerIsRejected() {
		assertEquals(REJECTED, select(homeSession, MODE, "a", "a"));
	}

	@Test
	void wrongNumberOfPlayersIsRejected() {
		assertEquals(REJECTED, select(homeSession, MODE));
		assertEquals(REJECTED, select(homeSession, MODE, "a", "b", "c"));
	}

	private void show(IDialogParameter dialogParameter) {
		when(game.getDialogParameter()).thenReturn(dialogParameter);
	}

	private DialogPlayerChoiceParameter dialog(int minSelects, int maxSelects) {
		return new DialogPlayerChoiceParameter("home", MODE, new String[]{"a", "b", "c"}, null, maxSelects, minSelects);
	}

	private Optional<List<String>> select(Session session, PlayerChoiceMode mode, String... ids) {
		Player<?>[] players = Arrays.stream(ids).map(id -> {
			Player<?> player = mock(Player.class);
			when(player.getId()).thenReturn(id);
			return player;
		}).toArray(Player<?>[]::new);
		return service.findSelection(gameState,
			new ReceivedCommand(new ClientCommandPlayerChoice(mode, players), session), MODE);
	}
}
