package com.fumbbl.ffb.client.state.logic;

import com.fumbbl.ffb.DiceDecoration;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.TurnMode;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.client.factory.LogicPluginFactory;
import com.fumbbl.ffb.client.net.ClientCommunication;
import com.fumbbl.ffb.client.state.logic.interaction.InteractionResult;
import com.fumbbl.ffb.client.state.logic.mixed.KickEmBlitzLogicModule;
import com.fumbbl.ffb.client.state.logic.plugin.LogicPlugin;
import com.fumbbl.ffb.client.state.logic.plugin.bb2025.BlockLogicExtensionPlugin;
import com.fumbbl.ffb.model.ActingPlayer;
import com.fumbbl.ffb.model.BlockKind;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.RosterPlayer;
import com.fumbbl.ffb.model.TargetSelectionState;
import com.fumbbl.ffb.model.Team;
import com.fumbbl.ffb.skill.bb2025.MonstrousMouth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * A blitzing player next to the blitz target, which has been nominated unless a test removes the target selection.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BlitzLogicModuleTest {

	private static final String ATTACKER_ID = "attacker";
	private static final String TARGET_ID = "target";
	private static final FieldCoordinate ATTACKER_COORDINATE = new FieldCoordinate(10, 7);
	private static final FieldCoordinate TARGET_COORDINATE = new FieldCoordinate(11, 7);
	private static final FieldCoordinate OTHER_OPPONENT_COORDINATE = new FieldCoordinate(10, 8);

	@Mock
	private FantasyFootballClient client;
	@Mock
	private Game game;
	@Mock
	private ClientCommunication communication;
	@Mock
	private LogicPluginFactory logicPluginFactory;
	@Mock
	private Team teamAway;

	private FieldModel fieldModel;
	private ActingPlayer actingPlayer;
	private RosterPlayer attacker;
	private RosterPlayer target;
	private BlitzLogicModule logicModule;

	@BeforeEach
	void setUp() {
		fieldModel = new FieldModel(game);
		actingPlayer = new ActingPlayer(game);
		given(client.getGame()).willReturn(game);
		given(client.getCommunication()).willReturn(communication);
		given(game.getFieldModel()).willReturn(fieldModel);
		given(game.getActingPlayer()).willReturn(actingPlayer);
		given(game.getTurnMode()).willReturn(TurnMode.REGULAR);
		given(game.getTeamAway()).willReturn(teamAway);
		doReturn(logicPluginFactory).when(game).getFactory(FactoryType.Factory.LOGIC_PLUGIN);

		attacker = place(ATTACKER_ID, ATTACKER_COORDINATE, PlayerState.MOVING);
		target = opponent(TARGET_ID, TARGET_COORDINATE);

		actingPlayer.setPlayerId(ATTACKER_ID);
		actingPlayer.setPlayerAction(PlayerAction.BLITZ_MOVE);
		fieldModel.setTargetSelectionState(new TargetSelectionState(TARGET_ID));
		fieldModel.add(new DiceDecoration(TARGET_COORDINATE, 1, BlockKind.BLOCK));
	}

	/**
	 * The attacker has Monstrous Mouth.
	 */
	@Nested
	class Bb2025 {

		@BeforeEach
		void setUp() {
			MonstrousMouth monstrousMouth = new MonstrousMouth();
			monstrousMouth.postConstruct();
			attacker.addSkill(monstrousMouth);
			useBlockPlugin(new BlockLogicExtensionPlugin());
			logicModule = new BlitzLogicModule(client);
		}

		@Test
		void blockMenuOffersChompForBlitzTarget() {
			InteractionResult result = logicModule.playerInteraction(target);

			assertEquals(InteractionResult.Kind.SELECT_ACTION, result.getKind());
			assertTrue(result.getActionContext().getActions().contains(ClientAction.CHOMP));
		}

		@Test
		void blockMenuOffersChompForBlitzTargetWhenAttackerFailedTakeRoot() {
			// the server keeps the action as blitz move after a failed Take Root, the player only becomes rooted
			fieldModel.setPlayerState(attacker, fieldModel.getPlayerState(attacker).changeRooted(true));

			InteractionResult result = logicModule.playerInteraction(target);

			assertEquals(InteractionResult.Kind.SELECT_ACTION, result.getKind());
			assertTrue(result.getActionContext().getActions().contains(ClientAction.CHOMP));
		}

		@Test
		void blockMenuDoesNotOfferChompForTargetAlreadyChompedByAttacker() {
			// another adjacent opponent could still be chomped, which must not matter for the target
			opponent("otherOpponent", OTHER_OPPONENT_COORDINATE);
			fieldModel.addChomp(attacker, target);

			InteractionResult result = logicModule.playerInteraction(target);

			assertEquals(InteractionResult.Kind.SELECT_ACTION, result.getKind());
			assertTrue(result.getActionContext().getActions().contains(ClientAction.BLOCK));
			assertFalse(result.getActionContext().getActions().contains(ClientAction.CHOMP));
		}

		@Test
		void chompHotkeyTargetsBlitzTarget() {
			Optional<Player<?>> hotkeyTarget = logicModule.blitzTargetFor(ClientAction.CHOMP);

			assertTrue(hotkeyTarget.isPresent());
			assertSame(target, hotkeyTarget.get());
		}

		@Test
		void chompHotkeySendsChompAgainstBlitzTarget() {
			logicModule.blitzTargetFor(ClientAction.CHOMP).ifPresent(player -> logicModule.perform(player, ClientAction.CHOMP));

			verify(communication).sendBlock(ATTACKER_ID, target, false, false, false, false, true);
			verify(communication, never()).sendBlock(anyString(), same(attacker), anyBoolean(), anyBoolean(), anyBoolean(),
				anyBoolean(), anyBoolean());
		}

		@Test
		void blockHotkeyTargetsBlitzTarget() {
			logicModule.blitzTargetFor(ClientAction.BLOCK).ifPresent(player -> logicModule.perform(player, ClientAction.BLOCK));

			verify(communication).sendBlock(ATTACKER_ID, target, false, false, false, false, false);
		}

		@Test
		void chompHotkeyHasNoTargetWhenTargetIsAlreadyChomped() {
			fieldModel.addChomp(attacker, target);

			assertFalse(logicModule.blitzTargetFor(ClientAction.CHOMP).isPresent());
			assertTrue(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
		}

		@Test
		void hotkeyHasNoTargetForBlockActionTheAttackerLacks() {
			assertFalse(logicModule.blitzTargetFor(ClientAction.STAB).isPresent());
		}

		@Test
		void hotkeyHasNoTargetWhenBlitzTargetIsNotAdjacent() {
			fieldModel.setPlayerCoordinate(target, new FieldCoordinate(13, 7));
			fieldModel.clearDiceDecorations();

			assertFalse(logicModule.blitzTargetFor(ClientAction.CHOMP).isPresent());
			assertFalse(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
		}

		@Test
		void hotkeyHasNoTargetAfterBlitzBlock() {
			actingPlayer.setHasBlocked(true);

			assertFalse(logicModule.blitzTargetFor(ClientAction.CHOMP).isPresent());
		}

		@Test
		void hotkeyNeverTargetsActingPlayer() {
			fieldModel.setTargetSelectionState(new TargetSelectionState(ATTACKER_ID));

			assertFalse(logicModule.blitzTargetFor(ClientAction.CHOMP).isPresent());
			assertFalse(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
		}
	}

	/**
	 * Both use the mixed block plugin, only BB2020 nominates the blitz target.
	 */
	@Nested
	class Bb2016AndBb2020 {

		@BeforeEach
		void setUp() {
			useBlockPlugin(new com.fumbbl.ffb.client.state.logic.plugin.mixed.BlockLogicExtensionPlugin());
			logicModule = new BlitzLogicModule(client);
		}

		@Test
		void blockHotkeySendsBlockAgainstNominatedBlitzTarget() {
			logicModule.blitzTargetFor(ClientAction.BLOCK).ifPresent(player -> logicModule.perform(player, ClientAction.BLOCK));

			verify(communication).sendBlock(ATTACKER_ID, target, false, false, false, false, false);
			verify(communication, never()).sendBlock(anyString(), same(attacker), anyBoolean(), anyBoolean(), anyBoolean(),
				anyBoolean(), anyBoolean());
		}

		@Test
		void hotkeyNeverTargetsActingPlayer() {
			fieldModel.setTargetSelectionState(new TargetSelectionState(ATTACKER_ID));

			assertFalse(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
		}

		@Test
		void blockHotkeyTargetsOnlyBlockableOpponentWithoutNominatedTarget() {
			fieldModel.setTargetSelectionState(null);

			logicModule.blitzTargetFor(ClientAction.BLOCK).ifPresent(player -> logicModule.perform(player, ClientAction.BLOCK));

			verify(communication).sendBlock(ATTACKER_ID, target, false, false, false, false, false);
		}

		@Test
		void blockHotkeyHasNoTargetWithSeveralBlockableOpponentsAndNoNominatedTarget() {
			fieldModel.setTargetSelectionState(null);
			opponent("otherOpponent", OTHER_OPPONENT_COORDINATE);
			fieldModel.add(new DiceDecoration(OTHER_OPPONENT_COORDINATE, 1, BlockKind.BLOCK));

			assertFalse(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
		}

		@Test
		void hotkeyHasNoTargetWithoutBlockableOpponentAndNoNominatedTarget() {
			fieldModel.setTargetSelectionState(null);
			fieldModel.clearDiceDecorations();

			assertFalse(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
		}
	}

	@Nested
	class KickEmBlitz {

		@BeforeEach
		void setUp() {
			useBlockPlugin(new BlockLogicExtensionPlugin());
			actingPlayer.setPlayerAction(PlayerAction.KICK_EM_BLITZ);
			logicModule = new KickEmBlitzLogicModule(client);
		}

		@Test
		void blockHotkeysHaveNoTargetEvenNextToBlockableTarget() {
			assertFalse(logicModule.blitzTargetFor(ClientAction.BLOCK).isPresent());
			assertFalse(logicModule.blitzTargetFor(ClientAction.CHAINSAW).isPresent());
		}
	}

	private void useBlockPlugin(LogicPlugin plugin) {
		given(logicPluginFactory.forType(LogicPlugin.Type.BLOCK)).willReturn(plugin);
	}

	private RosterPlayer opponent(String id, FieldCoordinate coordinate) {
		RosterPlayer opponent = place(id, coordinate, PlayerState.STANDING);
		opponent.setTeam(teamAway);
		given(teamAway.hasPlayer(opponent)).willReturn(true);
		return opponent;
	}

	private RosterPlayer place(String id, FieldCoordinate coordinate, int base) {
		RosterPlayer player = new RosterPlayer();
		player.setId(id);
		player.setMovement(6);
		given(game.getPlayerById(id)).willAnswer(invocation -> player);
		fieldModel.setPlayerCoordinate(player, coordinate);
		fieldModel.setPlayerState(player, new PlayerState(base).changeActive(true));
		return player;
	}
}
