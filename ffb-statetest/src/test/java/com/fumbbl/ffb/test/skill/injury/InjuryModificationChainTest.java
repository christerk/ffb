package com.fumbbl.ffb.test.skill.injury;

import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.CommonPropertyValue;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.PlayerAction;
import com.fumbbl.ffb.PlayerChoiceMode;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.Weather;
import com.fumbbl.ffb.dialog.DialogInjuryModificationChoiceParameter;
import com.fumbbl.ffb.dialog.DialogPlayerChoiceParameter;
import com.fumbbl.ffb.dialog.DialogSkillUseParameter;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.InjuryModificationOption;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.model.skill.Skill;
import com.fumbbl.ffb.net.commands.ClientCommandBlock;
import com.fumbbl.ffb.net.commands.ClientCommandFoul;
import com.fumbbl.ffb.net.commands.ClientCommandInjuryModificationChoice;
import com.fumbbl.ffb.net.commands.ClientCommandUseSkill;
import com.fumbbl.ffb.option.GameOptionBoolean;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.server.GameState;
import com.fumbbl.ffb.server.step.IStep;
import com.fumbbl.ffb.server.step.StepId;
import com.fumbbl.ffb.test.Commands;
import com.fumbbl.ffb.test.GameStateBuilder;
import com.fumbbl.ffb.test.StepEngine;
import com.fumbbl.ffb.test.TestRolls;
import com.fumbbl.ffb.test.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class InjuryModificationChainTest {

	private TestServer testServer;

	@BeforeEach
	public void setUp() throws Exception {
		testServer = new TestServer();
	}

	@Test
	public void crushingBlowBreaksArmourWhenAccepted() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Crushing Blow"), defender -> {
		}, 9);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		IStep step = blockBothDown(state);

		assertEquals(StepId.HANDLE_DROP_PLAYER_CONTEXT, step.getId());
		DialogSkillUseParameter dialog = skillUseDialog(state);
		assertEquals("home1", dialog.getPlayerId());
		assertEquals("Crushing Blow", dialog.getSkill().getName());

		StepEngine.respond(state, useSkill(state, "home1", "Crushing Blow", true));

		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
		assertTrue(skillUsed(state, "home1", "Crushing Blow"));
	}

	@Test
	public void declinedCrushingBlowKeepsArmourIntact() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Crushing Blow"), defender -> {
		}, 9);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		StepEngine.respond(state, useSkill(state, "home1", "Crushing Blow", false));

		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
		assertFalse(skillUsed(state, "home1", "Crushing Blow"));
		assertNull(state.getGame().getDialogParameter());
	}

	@Test
	public void crushingBlowThenDwarfenGritReRollKeepsModifier() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Crushing Blow"),
			defender -> defender.skill("Dwarfen Grit"), 9);
		// root armour 8 holds; CB child: 9 breaks -> injury roll; DG child re-roll 4+3+1 = 8 holds
		TestRolls.on(state).armor(4, 4).injury(2, 2).armor(4, 3);
		blockBothDown(state);

		StepEngine.respond(state, useSkill(state, "home1", "Crushing Blow", true));

		DialogSkillUseParameter dialog = skillUseDialog(state);
		assertEquals("away1", dialog.getPlayerId());
		assertEquals("Dwarfen Grit", dialog.getSkill().getName());

		StepEngine.respond(state, useSkill(state, "away1", "Dwarfen Grit", true));

		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
		assertTrue(skillUsed(state, "away1", "Dwarfen Grit"));
		assertTrue(skillUsed(state, "home1", "Crushing Blow"));
	}

	@Test
	public void dwarfenGritReRollBreakingAgainIsKept() {
		GameState state = setUpBothDown(attacker -> {
		}, defender -> defender.skill("Dwarfen Grit"), 8);
		// root armour 8 breaks -> injury 4; DG re-roll 5 holds
		TestRolls.on(state).armor(4, 4).injury(2, 2).armor(3, 2);
		blockBothDown(state);

		assertEquals("Dwarfen Grit", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "away1", "Dwarfen Grit", true));

		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void krumpAndSmashReRollBreakingArmourDoesNotOfferDwarfenGrit() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Krump and Smash"),
			defender -> defender.skill("Dwarfen Grit"), 9);
		// root 4 holds; K&S re-roll 10 breaks -> injury 4
		TestRolls.on(state).armor(2, 2).armor(5, 5).injury(2, 2);
		blockBothDown(state);

		assertEquals("Krump and Smash", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Krump and Smash", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
		assertFalse(skillUsed(state, "away1", "Dwarfen Grit"));
	}

	@Test
	public void declineIsNotAskedAgainForTheSameNode() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Crushing Blow").skill("Krump and Smash"),
			defender -> {
			}, 9);
		TestRolls.on(state).armor(4, 4).armor(1, 1).injury(2, 2);
		blockBothDown(state);

		DialogInjuryModificationChoiceParameter dialog =
			(DialogInjuryModificationChoiceParameter) state.getGame().getDialogParameter();
		assertNotNull(dialog);
		assertEquals(2, dialog.getOptions().size());

		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(Collections.emptyList()));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
		assertFalse(skillUsed(state, "home1", "Crushing Blow"));
		assertFalse(skillUsed(state, "home1", "Krump and Smash"));
	}

	@Test
	public void selectionDialogAcceptsOfferedOptionOnly() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Crushing Blow").skill("Krump and Smash"),
			defender -> {
			}, 9);
		TestRolls.on(state).armor(4, 4).armor(1, 1).injury(2, 2);
		blockBothDown(state);

		Skill dwarfenGrit = skill(state, "Dwarfen Grit");
		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(Collections.singletonList(dwarfenGrit)));
		assertNotNull(state.getGame().getDialogParameter(), "Unknown option must be rejected");

		DialogInjuryModificationChoiceParameter dialog =
			(DialogInjuryModificationChoiceParameter) state.getGame().getDialogParameter();
		InjuryModificationOption crushingBlow = dialog.getOptions().stream()
			.filter(option -> option.getSkills().size() == 1 && option.getSkills().get(0).getName().equals("Crushing Blow"))
			.findFirst().orElseThrow(IllegalStateException::new);
		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(crushingBlow.getSkills()));

		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
		assertTrue(skillUsed(state, "home1", "Crushing Blow"));
		assertFalse(skillUsed(state, "home1", "Krump and Smash"));
	}

	@Test
	public void savageMaulingReRollsInjuryOnce() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Savage Mauling"), defender -> {
		}, 8);
		// armour 8 breaks, injury 4 stunned, re-roll 8 KO
		TestRolls.on(state).armor(4, 4).injury(2, 2).injury(4, 4);
		blockBothDown(state);

		assertEquals("Savage Mauling", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Savage Mauling", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void savageMaulingIsNotOfferedAfterChoosingMightyBlowForTheInjury() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Savage Mauling"), defender -> {
		}, 8);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 10 breaks, injury 7 stunned, +1 knocks out
		TestRolls.on(state).armor(5, 5).injury(4, 3);
		blockBothDown(state);

		DialogInjuryModificationChoiceParameter dialog = selectionDialog(state);
		assertEquals("Modify Injury", dialog.getTitle());
		InjuryModificationOption mightyBlow = option(dialog, "Mighty Blow");
		assertEquals("Knocked Out", mightyBlow.getDescription());
		assertEquals("Re-roll Injury", option(dialog, "Savage Mauling").getDescription());

		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(mightyBlow.getSkills()));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
		assertFalse(skillUsed(state, "home1", "Savage Mauling"));
	}

	@Test
	public void mightyBlowIsOfferedAfterSavageMaulingReRoll() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Savage Mauling"), defender -> {
		}, 8);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 10 breaks, injury 7 stunned, re-roll 7 stunned, +1 knocks out
		TestRolls.on(state).armor(5, 5).injury(4, 3).injury(3, 4);
		blockBothDown(state);

		StepEngine.respond(state,
			new ClientCommandInjuryModificationChoice(option(selectionDialog(state), "Savage Mauling").getSkills()));

		assertEquals("Mighty Blow", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
		assertTrue(skillUsed(state, "home1", "Savage Mauling"));
	}

	@Test
	public void noModificationSkillsResolveWithoutDialog() {
		GameState state = setUpBothDown(attacker -> {
		}, defender -> {
		}, 8);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void mightyBlowIsAppliedAutomaticallyWhenNotOptional() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalMightyBlowBreaksArmourWhenAccepted() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		DialogSkillUseParameter dialog = skillUseDialog(state);
		assertEquals("home1", dialog.getPlayerId());
		assertEquals("Mighty Blow", dialog.getSkill().getName());

		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void declinedOptionalMightyBlowKeepsArmourIntact() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", false));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalMightyBlowIsOfferedOnInjuryWhenArmourBrokeUnmodified() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 10 breaks, injury 7 stunned, +1 knocks out
		TestRolls.on(state).armor(5, 5).injury(4, 3);
		blockBothDown(state);

		assertEquals("Mighty Blow", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalMightyBlowIsOfferedAgainstStuntyBadlyHurtToRollForCasualty() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> defender.skill("Stunty"), 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 10 breaks, injury 9 is badly hurt for Stunty, +1 rolls for casualty
		TestRolls.on(state).armor(5, 5).injury(4, 5).casualty(16);
		blockBothDown(state);

		assertEquals("Mighty Blow", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.RIP, playerState(state, "away1").getBase());
	}

	@Test
	public void declinedOptionalMightyBlowKeepsStuntyBadlyHurt() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> defender.skill("Stunty"), 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		TestRolls.on(state).armor(5, 5).injury(4, 5);
		blockBothDown(state);

		assertEquals("Mighty Blow", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", false));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.BADLY_HURT, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalMightyBlowIsNotOfferedWhenItChangesNothing() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 4 holds even with +1
		TestRolls.on(state).armor(2, 2);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalClawsBreaksArmourWhenAccepted() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Claws"), defender -> {
		}, 10);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_CLAWS);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		assertEquals("Claws", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Claws", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void declinedOptionalClawsKeepsArmourIntact() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Claws"), defender -> {
		}, 10);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_CLAWS);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		StepEngine.respond(state, useSkill(state, "home1", "Claws", false));

		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalMightyBlowAcceptedOnArmourIsNotOfferedOnInjury() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 8 + 1 breaks, injury 7 stunned would become KO with another +1
		TestRolls.on(state).armor(4, 4).injury(4, 3);
		blockBothDown(state);

		StepEngine.respond(state, useSkill(state, "home1", "Mighty Blow", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalMightyBlowAndCrushingBlowAreOfferedOnlyCombinedWhenBothAreNeeded() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Crushing Blow"), defender -> {
		}, 10);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		// armour 8 needs +2
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		assertTrue(state.getGame().getDialogParameter() instanceof DialogInjuryModificationChoiceParameter,
			"Expected selection dialog, was " + state.getGame().getDialogParameter());
		DialogInjuryModificationChoiceParameter dialog =
			(DialogInjuryModificationChoiceParameter) state.getGame().getDialogParameter();
		assertEquals("Modify Armour", dialog.getTitle());
		assertEquals(1, dialog.getOptions().size());
		assertEquals(2, dialog.getOptions().get(0).getSkills().size());
		assertEquals("Breaks Armour", dialog.getOptions().get(0).getDescription());

		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(dialog.getOptions().get(0).getSkills()));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
		assertTrue(skillUsed(state, "home1", "Crushing Blow"));
	}

	@Test
	public void automaticMightyBlowIsOfferedWhileCrushingBlowIsUnused() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Crushing Blow"), defender -> {
		}, 9);
		// armour 8 needs +1, both can break it
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		DialogInjuryModificationChoiceParameter dialog = selectionDialog(state);
		assertEquals("Breaks Armour", option(dialog, "Mighty Blow").getDescription());
		assertEquals("Breaks Armour", option(dialog, "Crushing Blow").getDescription());

		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(option(dialog, "Mighty Blow").getSkills()));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
		assertFalse(skillUsed(state, "home1", "Crushing Blow"));
	}

	@Test
	public void automaticMightyBlowIsAppliedOnceCrushingBlowIsUsed() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Crushing Blow"), defender -> {
		}, 9);
		Player<?> attacker = state.getGame().getPlayerById("home1");
		attacker.markUsed(skill(state, "Crushing Blow"), state.getGame());
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void automaticMightyBlowStaysAutomaticOnInjuryWhileCrushingBlowIsUnused() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Crushing Blow"), defender -> {
		}, 9);
		// armour 10 breaks unmodified, injury 7 +1 from Mighty Blow knocks out
		TestRolls.on(state).armor(5, 5).injury(4, 3);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
		assertFalse(skillUsed(state, "home1", "Crushing Blow"));
	}

	@Test
	public void automaticMightyBlowIsNotOfferedWhenCrushingBlowCannotHelp() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Crushing Blow"), defender -> {
		}, 10);
		// armour 6 holds even with Mighty Blow and Crushing Blow
		TestRolls.on(state).armor(3, 3);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void automaticClawsIsUsedInsteadOfAutomaticMightyBlowWhenBothBreakArmour() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Claws"), defender -> {
		}, 9);
		// armour 8 breaks with Claws and with Mighty Blow, injury 7 +1 from Mighty Blow knocks out
		TestRolls.on(state).armor(4, 4).injury(4, 3);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalClawsIsNotOfferedAgainstIronHardSkin() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Claws"), defender -> defender.skill("Iron Hard Skin"),
			10);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_CLAWS);
		TestRolls.on(state).armor(4, 4);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void mightyBlowIsAppliedAutomaticallyWhenOnlyTheOpposingCoachAsksForIt() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
		}, 9);
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
		TestRolls.on(state).armor(4, 4).injury(2, 2);
		blockBothDown(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void mightyBlowIsAppliedAutomaticallyWithoutOrWithUnknownSetting() {
		for (String setting : new String[]{null, "unknownValue"}) {
			GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow"), defender -> {
			}, 9);
			state.setGameplaySetting(true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW, setting);
			TestRolls.on(state).armor(4, 4).injury(2, 2);
			blockBothDown(state);

			assertNull(state.getGame().getDialogParameter(), String.valueOf(setting));
			assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase(), String.valueOf(setting));
		}
	}

	@Test
	public void sneakyPairOnFoulIsOfferedWithTheDirtyPlayerSetting() {
		GameState state = setUpSneakyPair(PlayerState.PRONE, 11);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER);
		// armour 9 +1 assist does not break AV 11, A Sneaky Pair would
		TestRolls.on(state).armor(5, 4);
		foul(state);

		DialogSkillUseParameter dialog = skillUseDialog(state);
		assertEquals("A Sneaky Pair", dialog.getSkill().getName());
	}

	@Test
	public void sneakyPairOnFoulIgnoresTheStabSetting() {
		GameState state = setUpSneakyPair(PlayerState.PRONE, 11);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_SNEAKY_PAIR);
		TestRolls.on(state).armor(5, 4).injury(2, 1);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void sneakyPairOnStabIsOfferedWithTheStabSetting() {
		GameState state = setUpSneakyPair(PlayerState.STANDING, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_SNEAKY_PAIR);
		// armour 8 does not break AV 9, A Sneaky Pair would
		TestRolls.on(state).armor(5, 3);
		stab(state);

		DialogSkillUseParameter dialog = skillUseDialog(state);
		assertEquals("A Sneaky Pair", dialog.getSkill().getName());
	}

	@Test
	public void sneakyPairOnStabIsOfferedWhenItKnocksOutAStunty() {
		GameState state = setUpSneakyPair(PlayerState.STANDING, 9, attacker -> {
		}, defender -> defender.skill("Stunty"));
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_SNEAKY_PAIR);
		// armour 10 breaks AV 9, injury 6 stuns, +1 from A Sneaky Pair is a 7 and knocks out a Stunty
		TestRolls.on(state).armor(5, 5).injury(3, 3);
		stab(state);

		assertEquals("A Sneaky Pair", skillUseDialog(state).getSkill().getName());
	}

	@Test
	public void lethalFlightIsOfferedWhenItKnocksOutAStunty() {
		GameState state = setUpLethalFlight(defender -> defender.skill("Stunty"));
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_LETHAL_FLIGHT);
		// armour 10 breaks AV 7, injury 6 stuns, +1 from Lethal Flight is a 7 and knocks out a Stunty
		throwOntoOpponent(state, 3, 3);

		assertEquals("Lethal Flight", skillUseDialog(state).getSkill().getName());
	}

	@Test
	public void lethalFlightIsNotOfferedWhenItOnlyStuns() {
		GameState state = setUpLethalFlight(defender -> {
		});
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_LETHAL_FLIGHT);
		// injury 7 with Lethal Flight still stuns without Stunty
		throwOntoOpponent(state, 3, 3);

		assertFalse(state.getGame().getDialogParameter() instanceof DialogSkillUseParameter);
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void stuntyIsKnockedOutByALandingThatGrantsSpp() {
		GameState state = setUpLethalFlight(defender -> defender.skill("Stunty"));
		// automatic Lethal Flight: injury 6 +1 is a 7 and knocks out a Stunty
		throwOntoOpponent(state, 3, 3);

		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void sneakyPairOnStabByAStuntyIsOfferedWhenItKnocksOutAStunty() {
		GameState state = setUpSneakyPair(PlayerState.STANDING, 9, attacker -> attacker.skill("Stunty"),
			defender -> defender.skill("Stunty"));
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_SNEAKY_PAIR);
		TestRolls.on(state).armor(5, 5).injury(3, 3);
		stab(state);

		assertEquals("A Sneaky Pair", skillUseDialog(state).getSkill().getName());
	}

	@Test
	public void sneakyPairOnStabIgnoresTheDirtyPlayerSetting() {
		GameState state = setUpSneakyPair(PlayerState.STANDING, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER);
		TestRolls.on(state).armor(5, 3).injury(2, 1);
		stab(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void automaticDirtyPlayerIsOfferedWhileOldProIsUnused() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player").skill("Pro").skill("Old Pro"), 9);
		// armour 8 does not break AV 9, Dirty Player or an Old Pro re-roll would
		TestRolls.on(state).armor(5, 3);
		foul(state);

		DialogInjuryModificationChoiceParameter dialog = selectionDialog(state);
		assertEquals("Breaks Armour", option(dialog, "Dirty Player").getDescription());
		assertNotNull(option(dialog, "Old Pro"));
	}

	@Test
	public void automaticDirtyPlayerStaysAutomaticOnInjuryWhileOldProIsUnused() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player").skill("Pro").skill("Old Pro"), 9);
		// armour 9 breaks unmodified, injury 7 +1 from Dirty Player knocks out
		TestRolls.on(state).armor(5, 4).injury(4, 3);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void automaticDirtyPlayerIsNotOfferedWhenOldProCannotHelp() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player").skill("Pro").skill("Old Pro"), 10);
		// armour 3 holds even with Dirty Player and an Old Pro re-roll
		TestRolls.on(state).armor(1, 2);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void dirtyPlayerIsOfferedWhenItWouldBreakArmour() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player"), 9);
		foulSetting(state, CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK_ARMOUR_BREAK);
		// armour 8 does not break AV 9, Dirty Player would
		TestRolls.on(state).armor(5, 3);
		foul(state);

		assertEquals("Dirty Player", skillUseDialog(state).getSkill().getName());
	}

	@Test
	public void dirtyPlayerAskingOnArmourBreakIsAutomaticOnInjury() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player"), 9);
		foulSetting(state, CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK_ARMOUR_BREAK);
		// armour 9 breaks unmodified, injury 7 +1 from Dirty Player knocks out
		TestRolls.on(state).armor(5, 4).injury(4, 3);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void offensiveAssistsAreAppliedAutomaticallyUnlessTheFoulingCoachAsksForThem() {
		for (String setting : new String[]{null, CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ALWAYS}) {
			GameState state = setUpAssistedFoul(false, 9);
			state.setGameplaySetting(true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS, setting);
			askFor(state, false, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
			// armour 8 +1 assist breaks AV 9
			TestRolls.on(state).armor(5, 3).injury(2, 1);
			foul(state);

			assertNull(state.getGame().getDialogParameter());
			assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase(), String.valueOf(setting));
		}
	}

	@Test
	public void optionalOffensiveAssistsBreakArmourWhenAccepted() {
		GameState state = setUpAssistedFoul(false, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		TestRolls.on(state).armor(5, 3).injury(2, 1);
		foul(state);

		DialogInjuryModificationChoiceParameter dialog = selectionDialog(state);
		assertEquals(1, dialog.getOptions().size());
		assertEquals("Breaks Armour", option(dialog, "Offensive Assists").getDescription());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());

		choose(state, "Offensive Assists");

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void declinedOffensiveAssistsKeepArmourIntact() {
		GameState state = setUpAssistedFoul(false, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		TestRolls.on(state).armor(5, 3);
		foul(state);

		selectionDialog(state);
		choose(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsAreNotOfferedWhenTheyChangeNothing() {
		// armour 7 +1 assist holds AV 9, armour 9 breaks it without assists
		for (int die : new int[]{2, 4}) {
			GameState state = setUpAssistedFoul(false, 9);
			askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
			TestRolls.on(state).armor(5, die).injury(2, 1);
			foul(state);

			assertNull(state.getGame().getDialogParameter());
			assertEquals(die == 2 ? PlayerState.PRONE : PlayerState.STUNNED, playerState(state, "away1").getBase());
		}
	}

	@Test
	public void optionalOffensiveAssistsCancelDefensiveAssists() {
		GameState state = setUpAssistedFoul(true, 8);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// armour 8 -1 defensive assist holds AV 8, the offensive assist cancels it
		TestRolls.on(state).armor(5, 3).injury(2, 1);
		foul(state);

		selectionDialog(state);
		choose(state, "Offensive Assists");

		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsAreNotOfferedWhenDefensiveAssistsStillPreventTheBreak() {
		GameState state = setUpAssistedFoul(true, 9);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// armour 8 +1 -1 holds AV 9
		TestRolls.on(state).armor(5, 3);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsAreNotOfferedAgainstIronHardSkin() {
		GameState state = setUpAssistedFoul(false, 9, attacker -> {
		}, defender -> defender.skill("Iron Hard Skin"));
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		TestRolls.on(state).armor(5, 3);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsAndDirtyPlayerAreCombinedWhenBothAreNeeded() {
		GameState state = setUpAssistedFoul(false, 10, attacker -> attacker.skill("Dirty Player"), defender -> {
		});
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER);
		// armour 8 +1 +1 breaks AV 10
		TestRolls.on(state).armor(5, 3).injury(2, 1);
		foul(state);

		assertEquals(Collections.singletonList("Dirty Player + Offensive Assists"),
			selectionDialog(state).getOptions().stream().map(InjuryModificationOption::getLabel).collect(Collectors.toList()));
		choose(state, "Dirty Player", "Offensive Assists");

		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsKeepAutomaticDirtyPlayerForTheInjuryRoll() {
		GameState state = setUpAssistedFoul(false, 9, attacker -> attacker.skill("Dirty Player"), defender -> {
		});
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// either breaks armour 8, injury 7 +1 from Dirty Player knocks out
		TestRolls.on(state).armor(5, 3).injury(4, 3);
		foul(state);

		assertNotNull(option(selectionDialog(state), "Dirty Player"));
		choose(state, "Offensive Assists");

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void automaticDirtyPlayerStaysAutomaticWhenOffensiveAssistsAreNotNeeded() {
		GameState state = setUpAssistedFoul(true, 8, attacker -> attacker.skill("Dirty Player"), defender -> {
		});
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// armour 9 -1 breaks AV 8 without any help, Dirty Player applies to injury 7
		TestRolls.on(state).armor(5, 4).injury(4, 3);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsAreOfferedAfterAnOldProReRoll() {
		GameState state = setUpAssistedFoul(false, 9, attacker -> attacker.skill("Pro").skill("Old Pro"), defender -> {
		});
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// armour 3 holds, Old Pro can only reach 8 and needs the assist to break AV 9
		// the re-rolled die and the injury are rolled up front, the Pro roll follows
		TestRolls.on(state).armor(2, 1).general(6).injury(2, 1).general(6);
		foul(state);

		assertEquals("Old Pro", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Old Pro", true));
		selectionDialog(state);
		choose(state, "Offensive Assists");

		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void acceptedOffensiveAssistsAreKeptForADwarfenGritReRoll() {
		GameState state = setUpAssistedFoul(false, 9, attacker -> {
		}, defender -> defender.skill("Dwarfen Grit"));
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// both armour rolls are 8 and only break AV 9 with the assist
		TestRolls.on(state).armor(5, 3).injury(2, 1).armor(6, 2);
		foul(state);

		choose(state, "Offensive Assists");
		assertEquals("Dwarfen Grit", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "away1", "Dwarfen Grit", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void optionalOffensiveAssistsKeepAutomaticDirtyPlayerForTheInjuryRollAfterADwarfenGritReRoll() {
		GameState state = setUpAssistedFoul(false, 9, attacker -> attacker.skill("Dirty Player"),
			defender -> defender.skill("Dwarfen Grit"));
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		// armour 9 breaks without any help, the re-rolled 8 needs the assist or Dirty Player
		TestRolls.on(state).armor(5, 4).injury(4, 3).armor(5, 3);
		foul(state);

		assertEquals("Dwarfen Grit", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "away1", "Dwarfen Grit", true));

		assertNotNull(option(selectionDialog(state), "Dirty Player"));
		choose(state, "Offensive Assists");

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	@Test
	public void oldProIsOfferedWhenItNeedsAnOptionalDirtyPlayerToBreakArmour() {
		for (String setting : new String[]{CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK,
			CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK_ARMOUR_BREAK}) {
			GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player").skill("Pro").skill("Old Pro"), 9);
			foulSetting(state, setting);
			// armour 3 holds, Old Pro can only reach 8 and needs Dirty Player to break AV 9
			TestRolls.on(state).armor(2, 1).general(6).injury(2, 1).general(6);
			foul(state);

			assertEquals("Old Pro", skillUseDialog(state).getSkill().getName());
			StepEngine.respond(state, useSkill(state, "home1", "Old Pro", true));
			assertEquals("Dirty Player", skillUseDialog(state).getSkill().getName());
			StepEngine.respond(state, useSkill(state, "home1", "Dirty Player", true));

			assertNull(state.getGame().getDialogParameter());
			assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase(), setting);
		}
	}

	@Test
	public void oldProIsOfferedWhenItNeedsAnOptionalSneakyPairToBreakArmour() {
		GameState state = setUpSneakyPair(PlayerState.PRONE, 9, attacker -> attacker.skill("Pro").skill("Old Pro"),
			defender -> {
			});
		foulSetting(state, CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK);
		// the partner's assist is set to be asked for as well, it could replace A Sneaky Pair
		askFor(state, true, CommonProperty.SETTING_OPTIONAL_FOUL_ASSISTS);
		TestRolls.on(state).armor(1, 1).general(6).injury(2, 1).general(6);
		foul(state);

		// Old Pro reaches 7, A Sneaky Pair and the assist add 2
		assertEquals("Old Pro", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Old Pro", true));
		choose(state, "A Sneaky Pair", "Offensive Assists");

		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void oldProIsNotOfferedWhenAnOptionalDirtyPlayerCannotHelpEither() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player").skill("Pro").skill("Old Pro"), 10);
		foulSetting(state, CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK);
		// Old Pro can only reach 8, Dirty Player 9
		TestRolls.on(state).armor(2, 1);
		foul(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
	}

	@Test
	public void automaticDirtyPlayerNeededForOldProIsAppliedWithoutAsking() {
		GameState state = setUpFoul(attacker -> attacker.skill("Dirty Player").skill("Pro").skill("Old Pro"), 9);
		TestRolls.on(state).armor(2, 1).general(6).injury(2, 1).general(6);
		foul(state);

		assertEquals("Old Pro", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Old Pro", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void oldProIsOfferedWhenItNeedsAnOptionalMightyBlowToBreakArmour() {
		// armour 3 holds, Old Pro can only reach 8 and needs Mighty Blow to break AV 9
		assertOldProIsFollowedBy("Mighty Blow", CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW, 9);
	}

	@Test
	public void oldProIsOfferedWhenItNeedsOptionalClawsToBreakArmour() {
		// armour 3 holds, Old Pro can only reach 8 and needs Claws to break AV 10
		assertOldProIsFollowedBy("Claws", CommonProperty.SETTING_OPTIONAL_CLAWS, 10);
	}

	private void assertOldProIsFollowedBy(String skillName, CommonProperty setting, int defenderArmour) {
		GameState state = setUpBothDown(attacker -> attacker.skill(skillName).skill("Pro").skill("Old Pro"), defender -> {
		}, defenderArmour);
		askFor(state, true, setting);
		TestRolls.on(state).armor(2, 1).general(6).injury(2, 1).general(6);
		blockBothDown(state);

		assertEquals("Old Pro", skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", "Old Pro", true));
		assertEquals(skillName, skillUseDialog(state).getSkill().getName());
		StepEngine.respond(state, useSkill(state, "home1", skillName, true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "away1").getBase());
	}

	@Test
	public void oldProIsOnlyOfferedWithOptionalMightyBlowOnTopOfClawsIfTheyStack() {
		for (boolean doesNotStack : new boolean[]{true, false}) {
			GameState state = setUpBothDown(attacker -> attacker.skill("Claws").skill("Mighty Blow").skill("Pro")
				.skill("Old Pro"), defender -> {
			}, 9);
			state.getGame().getOptions().addOption(
				new GameOptionBoolean(GameOptionId.CLAW_DOES_NOT_STACK).setValue(doesNotStack));
			askFor(state, true, CommonProperty.SETTING_OPTIONAL_MIGHTY_BLOW);
			// Old Pro can only reach 7, which needs both Claws and Mighty Blow
			TestRolls.on(state).armor(1, 1).general(6).injury(2, 1);
			blockBothDown(state);

			if (doesNotStack) {
				assertNull(state.getGame().getDialogParameter());
				assertEquals(PlayerState.PRONE, playerState(state, "away1").getBase());
			} else {
				assertEquals("Old Pro", skillUseDialog(state).getSkill().getName());
			}
		}
	}

	private void choose(GameState state, String... skillNames) {
		StepEngine.respond(state, new ClientCommandInjuryModificationChoice(
			Arrays.stream(skillNames).map(name -> skill(state, name)).collect(Collectors.toList())));
	}

	@Test
	public void armBarIsAppliedAutomaticallyOnAFailedDodgeWithoutSetting() {
		GameState state = setUpArmBar(9, faller -> {
		});
		TestRolls.on(state).general(1).armor(5, 3).injury(2, 2);
		failDodge(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "home1").getBase());
	}

	@Test
	public void optionalArmBarBreaksArmourOnAFailedDodgeWhenAccepted() {
		GameState state = setUpArmBar(9, faller -> {
		});
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		// armour 8 holds against AV 9, injury 7 is not modified again after Arm Bar was used on the armour
		TestRolls.on(state).general(1).armor(5, 3).injury(4, 3);
		failDodge(state);

		assertArmBarOffered(state);
		StepEngine.respond(state, useSkill(state, "away1", "Arm Bar", true));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "home1").getBase());
	}

	@Test
	public void declinedArmBarKeepsArmourIntactOnAFailedDodge() {
		GameState state = setUpArmBar(9, faller -> {
		});
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3).injury(2, 2);
		failDodge(state);

		assertArmBarOffered(state);
		StepEngine.respond(state, useSkill(state, "away1", "Arm Bar", false));

		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase());
	}

	@Test
	public void optionalArmBarIsOfferedOnInjuryWhenArmourBrokeUnmodified() {
		GameState state = setUpArmBar(8, faller -> {
		});
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3).injury(4, 3);
		failDodge(state);

		assertArmBarOffered(state);
		StepEngine.respond(state, useSkill(state, "away1", "Arm Bar", true));

		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "home1").getBase());
	}

	@Test
	public void optionalArmBarIsNotOfferedAgainstIronHardSkin() {
		GameState state = setUpArmBar(9, faller -> faller.skill("Iron Hard Skin"));
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3);
		failDodge(state);

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase());
	}

	@Test
	public void casualtyWithoutNeedForOptionalArmBarIsStillCreditedToItsPlayer() {
		GameState state = setUpArmBar(8, faller -> {
		});
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3).injury(5, 5).casualty(1);
		failDodge(state);

		assertFalse(state.getGame().getDialogParameter() instanceof DialogSkillUseParameter);
		assertEquals(1, casualties(state, "away1"));
	}

	@Test
	public void optionalArmBarIsOfferedOnAFailedJump() {
		GameState state = setUpArmBar(9, faller -> faller.skill("Leap"));
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3).injury(2, 2);
		failJump(state);

		assertArmBarOffered(state);
		StepEngine.respond(state, useSkill(state, "away1", "Arm Bar", true));

		assertEquals(PlayerState.STUNNED, playerState(state, "home1").getBase());
	}

	@Test
	public void selectingOneOfSeveralArmBarPlayersUsesItWithoutAskingAgain() {
		GameState state = setUpSeveralArmBarPlayers();
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3).injury(2, 2);
		failDodge(state);

		assertArmBarPlayerChoice(state);
		StepEngine.respond(state, Commands.playerChoice(PlayerChoiceMode.ARM_BAR, state.getGame().getPlayerById("away2")));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.STUNNED, playerState(state, "home1").getBase());
	}

	@Test
	public void skippingTheSelectionOfSeveralArmBarPlayersDoesNotUseIt() {
		GameState state = setUpSeveralArmBarPlayers();
		askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
		TestRolls.on(state).general(1).armor(5, 3);
		failDodge(state);

		assertArmBarPlayerChoice(state);
		StepEngine.respond(state, Commands.playerChoice(PlayerChoiceMode.ARM_BAR));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase());
	}

	@Test
	public void selectingOneOfSeveralArmBarPlayersOnAFailedJumpUsesItAndCreditsTheCasualty() {
		for (int jumpRoll : new int[]{1, 2}) {
			GameState state = setUpSeveralArmBarPlayers("Leap");
			askFor(state, false, CommonProperty.SETTING_OPTIONAL_ARM_BAR);
			TestRolls.on(state).general(jumpRoll).armor(5, 3).injury(5, 5).casualty(1);
			failJump(state);

			assertArmBarPlayerChoice(state);
			StepEngine.respond(state, Commands.playerChoice(PlayerChoiceMode.ARM_BAR, state.getGame().getPlayerById("away2")));

			assertEquals(1, casualties(state, "away2"));
			assertEquals(0, casualties(state, "away1"));
		}
	}

	@Test
	public void skippingTheSelectionOfSeveralArmBarPlayersOnAFailedJumpDoesNotUseIt() {
		GameState state = setUpSeveralArmBarPlayers("Leap");
		TestRolls.on(state).general(1).armor(5, 3);
		failJump(state);

		assertArmBarPlayerChoice(state);
		StepEngine.respond(state, Commands.playerChoice(PlayerChoiceMode.ARM_BAR));

		assertNull(state.getGame().getDialogParameter());
		assertEquals(PlayerState.PRONE, playerState(state, "home1").getBase());
	}

	@Test
	public void casualtyWithAutomaticArmBarOnAFailedJumpIsCredited() {
		GameState state = setUpArmBar(9, faller -> faller.skill("Leap"));
		TestRolls.on(state).general(1).armor(5, 3).injury(5, 5).casualty(1);
		failJump(state);

		assertEquals(1, casualties(state, "away1"));
	}

	@Test
	public void divingTacklerUsesArmBarOnAFailedJump() {
		GameState state = new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025").withWeather(Weather.NICE)
			.withTeam(true, team -> team
				.player("home1", player -> player.at(12, 7).stats(6, 3, 3, 5, 9).skill("Leap")))
			.withTeam(false, team -> team
				.player("away1", player -> player.at(13, 7).stats(6, 3, 3, 5, 8).skill("Arm Bar").skill("Diving Tackle")))
			.build();
		// the jump succeeds unless Diving Tackle is used
		TestRolls.on(state).general(3).armor(5, 3).injury(5, 5).casualty(1);
		failJump(state);
		StepEngine.respond(state, Commands.playerChoice(PlayerChoiceMode.DIVING_TACKLE, state.getGame().getPlayerById("away1")));

		assertEquals(PlayerState.BADLY_HURT, playerState(state, "home1").getBase());
		assertEquals(1, casualties(state, "away1"));
	}

	@Test
	public void rootedPlayerUsesArmBarOnAFailedDodge() {
		GameState state = setUpArmBar(9, faller -> {
		});
		Game game = state.getGame();
		Player<?> armBarPlayer = game.getPlayerById("away1");
		game.getFieldModel().setPlayerState(armBarPlayer,
			game.getFieldModel().getPlayerState(armBarPlayer).changeRooted(true));
		TestRolls.on(state).general(1).armor(5, 3).injury(5, 5).casualty(1);
		failDodge(state);

		assertEquals(PlayerState.BADLY_HURT, playerState(state, "home1").getBase());
		assertEquals(1, casualties(state, "away1"));
	}

	private void failJump(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.MOVE));
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.MOVE, true));
		StepEngine.respond(state, Commands.move("home1", new FieldCoordinate(12, 7), new FieldCoordinate(10, 7)));
	}

	private int casualties(GameState state, String playerId) {
		Game game = state.getGame();
		return game.getGameResult().getPlayerResult(game.getPlayerById(playerId)).getCasualties();
	}

	private void assertArmBarPlayerChoice(GameState state) {
		DialogPlayerChoiceParameter dialog = (DialogPlayerChoiceParameter) state.getGame().getDialogParameter();
		assertEquals(PlayerChoiceMode.ARM_BAR, dialog.getPlayerChoiceMode());
		assertEquals(2, dialog.getPlayerIds().length);
		assertEquals(0, dialog.getMinSelects());
	}

	private GameState setUpSeveralArmBarPlayers(String... fallerSkills) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025").withWeather(Weather.NICE)
			.withTeam(true, team -> team
				.player("home1", player -> {
					player.at(12, 7).stats(6, 3, 3, 5, 9);
					Arrays.stream(fallerSkills).forEach(player::skill);
				}))
			.withTeam(false, team -> team
				.player("away1", player -> player.at(13, 7).stats(6, 3, 3, 5, 8).skill("Arm Bar"))
				.player("away2", player -> player.at(13, 8).stats(6, 3, 3, 5, 8).skill("Arm Bar")))
			.build();
	}

	private void assertArmBarOffered(GameState state) {
		DialogSkillUseParameter dialog = skillUseDialog(state);
		assertEquals("away1", dialog.getPlayerId());
		assertEquals("Arm Bar", dialog.getSkill().getName());
	}

	private GameState setUpArmBar(int fallerArmour, Consumer<GameStateBuilder.PlayerDef> faller) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025").withWeather(Weather.NICE)
			.withTeam(true, team -> team
				.player("home1", player -> faller.accept(player.at(12, 7).stats(6, 3, 3, 5, fallerArmour))))
			.withTeam(false, team -> team
				.player("away1", player -> player.at(13, 7).stats(6, 3, 3, 5, 8).skill("Arm Bar")))
			.build();
	}

	private void failDodge(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.MOVE));
		StepEngine.respond(state, Commands.move("home1", new FieldCoordinate(12, 7), new FieldCoordinate(11, 7)));
	}

	private GameState setUpAssistedFoul(boolean defensiveAssist, int defenderArmour) {
		return setUpAssistedFoul(defensiveAssist, defenderArmour, attacker -> {
		}, defender -> {
		});
	}

	private GameState setUpAssistedFoul(boolean defensiveAssist, int defenderArmour,
		Consumer<GameStateBuilder.PlayerDef> attackerSkills, Consumer<GameStateBuilder.PlayerDef> defenderSkills) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player("home1", player -> attackerSkills.accept(player.at(7, 7).stats(6, 3, 3, 5, 8)))
				.player("home2", player -> player.at(9, 7).stats(6, 3, 3, 5, 8)))
			.withTeam(false, team -> {
				team.player("away1", player -> defenderSkills.accept(player.at(8, 7).stats(6, 3, 3, 5, defenderArmour)
					.state(new PlayerState(PlayerState.PRONE).changeActive(true))));
				if (defensiveAssist) {
					team.player("away2", player -> player.at(6, 7).stats(6, 3, 3, 5, 8));
				}
			})
			.build();
	}

	private void foulSetting(GameState state, String value) {
		state.setGameplaySetting(true, CommonProperty.SETTING_OPTIONAL_DIRTY_PLAYER, value);
	}

	private GameState setUpFoul(Consumer<GameStateBuilder.PlayerDef> attacker, int defenderArmour) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player("home1", player -> {
					player.at(7, 7).stats(6, 3, 3, 5, 8);
					attacker.accept(player);
				}))
			.withTeam(false, team -> team
				.player("away1", player -> player.at(8, 7).stats(6, 3, 3, 5, defenderArmour)
					.state(new PlayerState(PlayerState.PRONE).changeActive(true))))
			.build();
	}

	private GameState setUpSneakyPair(int defenderState, int defenderArmour) {
		return setUpSneakyPair(defenderState, defenderArmour, attacker -> {
		}, defender -> {
		});
	}

	private GameState setUpSneakyPair(int defenderState, int defenderArmour,
		Consumer<GameStateBuilder.PlayerDef> attackerSkills, Consumer<GameStateBuilder.PlayerDef> defenderSkills) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player("home1", player -> attackerSkills.accept(player.at(7, 7).stats(6, 3, 3, 5, 8).skill("A Sneaky Pair")
					.skill("Stab")))
				.player("home2", player -> player.at(8, 8).stats(6, 3, 3, 5, 8).skill("A Sneaky Pair")))
			.withTeam(false, team -> team
				.player("away1", player -> defenderSkills.accept(player.at(8, 7).stats(6, 3, 3, 5, defenderArmour)
					.state(new PlayerState(defenderState).changeActive(true)))))
			.build();
	}

	/**
	 * The thrown player with Lethal Flight lands on away1 (AV 7) after scattering three times to the east.
	 */
	private GameState setUpLethalFlight(Consumer<GameStateBuilder.PlayerDef> defenderSkills) {
		return new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025").withWeather(Weather.NICE).withBallAt(3, 3)
			.withTeam(true, team -> team
				.player("home1", player -> player.at(12, 7).stats(6, 5, 3, 4, 9).skill("Throw Team-Mate"))
				.player("home2", player -> player.at(12, 8).stats(6, 2, 3, 0, 7).skill("Right Stuff")
					.skill("Lethal Flight")))
			.withTeam(false, team -> team
				.player("away1", player -> defenderSkills.accept(player.at(18, 7).stats(6, 3, 3, 5, 7))))
			.build();
	}

	private void throwOntoOpponent(GameState state, int injury1, int injury2) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.THROW_TEAM_MATE));
		StepEngine.respond(state, Commands.pickUpTeamMate("home1", "home2"));
		TestRolls.on(state).general(6).direction("east", "east", "east").armor(5, 5).injury(injury1, injury2)
			.direction("east").general(6);
		StepEngine.respond(state, Commands.throwTeamMate("home1", new FieldCoordinate(15, 7)));
	}

	private void foul(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.FOUL));
		StepEngine.respond(state, new ClientCommandFoul("home1", "away1", false));
	}

	private void stab(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.STAB));
		StepEngine.respond(state, new ClientCommandBlock("home1", "away1", true, false, false, false, false));
	}

	private void askFor(GameState state, boolean home, CommonProperty setting) {
		state.setGameplaySetting(home, setting, CommonPropertyValue.SETTING_OPTIONAL_MODIFIER_ASK);
	}

	@Test
	public void ramIsOfferedInsteadOfAutomaticMightyBlowAfterADwarfenGritReRoll() {
		GameState state = setUpBothDown(attacker -> attacker.skill("Mighty Blow").skill("Ram"),
			defender -> defender.skill("Dwarfen Grit"), 9);
		// armour 9 breaks without any help, the re-rolled 8 needs Ram or Mighty Blow, which knocks out on injury 7
		TestRolls.on(state).armor(5, 4).injury(4, 3).armor(5, 3);
		blockBothDown(state);
		StepEngine.respond(state, useSkill(state, "away1", "Dwarfen Grit", true));

		assertNotNull(option(selectionDialog(state), "Mighty Blow"));
		choose(state, "Ram");

		assertTrue(skillUsed(state, "home1", "Ram"));
		assertEquals(PlayerState.KNOCKED_OUT, playerState(state, "away1").getBase());
	}

	private GameState setUpBothDown(Consumer<GameStateBuilder.PlayerDef> attacker,
		Consumer<GameStateBuilder.PlayerDef> defender, int defenderArmour) {
		GameState state = new GameStateBuilder(testServer.getGameState())
			.withRule("BB2025")
			.withTeam(true, team -> team
				.player("home1", player -> {
					player.at(7, 7).stats(6, 3, 3, 5, 8).skill("Block");
					attacker.accept(player);
				}))
			.withTeam(false, team -> team
				.player("away1", player -> {
					player.at(8, 7).stats(6, 3, 3, 5, defenderArmour);
					defender.accept(player);
				}))
			.build();
		TestRolls.on(state).block("bothdown");
		return state;
	}

	private IStep blockBothDown(GameState state) {
		StepEngine.start(state);
		StepEngine.respond(state, Commands.selectPlayer("home1", PlayerAction.BLOCK));
		StepEngine.respond(state, Commands.block("home1", "away1"));
		return StepEngine.respond(state, Commands.blockChoice(0));
	}

	private DialogInjuryModificationChoiceParameter selectionDialog(GameState state) {
		assertTrue(state.getGame().getDialogParameter() instanceof DialogInjuryModificationChoiceParameter,
			"Expected selection dialog, was " + state.getGame().getDialogParameter());
		return (DialogInjuryModificationChoiceParameter) state.getGame().getDialogParameter();
	}

	private InjuryModificationOption option(DialogInjuryModificationChoiceParameter dialog, String skillName) {
		return dialog.getOptions().stream()
			.filter(option -> option.getSkills().size() == 1 && option.getSkills().get(0).getName().equals(skillName))
			.findFirst().orElseThrow(() -> new IllegalStateException("No option for " + skillName));
	}

	private DialogSkillUseParameter skillUseDialog(GameState state) {
		assertTrue(state.getGame().getDialogParameter() instanceof DialogSkillUseParameter,
			"Expected skill use dialog, was " + state.getGame().getDialogParameter());
		return (DialogSkillUseParameter) state.getGame().getDialogParameter();
	}

	private ClientCommandUseSkill useSkill(GameState state, String playerId, String skillName, boolean use) {
		return new ClientCommandUseSkill(skill(state, skillName), use, playerId, null, false);
	}

	private Skill skill(GameState state, String skillName) {
		return state.getGame().getRules().getSkillFactory().forName(skillName);
	}

	private boolean skillUsed(GameState state, String playerId, String skillName) {
		Player<?> player = state.getGame().getPlayerById(playerId);
		return player.isUsed(player.getSkillsIncludingTemporaryOnes().stream()
			.filter(skill -> skill.getName().equals(skillName)).findFirst().orElseThrow(IllegalStateException::new));
	}

	private PlayerState playerState(GameState state, String playerId) {
		Game game = state.getGame();
		return game.getFieldModel().getPlayerState(game.getPlayerById(playerId));
	}
}
