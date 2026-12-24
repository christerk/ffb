package com.fumbbl.ffb.skill.bb2025;

import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.injury.InjuryType;
import com.fumbbl.ffb.injury.bb2025.BombForSpp;
import com.fumbbl.ffb.injury.common.Block;
import com.fumbbl.ffb.injury.common.Bomb;
import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.FieldModel;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.Player;
import com.fumbbl.ffb.modifiers.InjuryModifier;
import com.fumbbl.ffb.modifiers.InjuryModifierContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MightyBlowTest {

	private final MightyBlow skill = new MightyBlow();
	private Game game;
	private Player<?> attacker;
	private Player<?> defender;

	@BeforeEach
	void setUp() {
		skill.postConstruct();
		game = mock(Game.class);
		attacker = mock(Player.class);
		defender = mock(Player.class);
		FieldModel fieldModel = mock(FieldModel.class);
		when(game.getFieldModel()).thenReturn(fieldModel);
		when(fieldModel.getPlayerState(attacker)).thenReturn(new PlayerState(PlayerState.STANDING));
		when(attacker.getSkillsIncludingTemporaryOnes()).thenReturn(Collections.singleton(skill));
	}

	@Test
	void injuryModifierAppliesToBlock() {
		assertTrue(injuryModifierApplies(new Block()));
	}

	@Test
	void injuryModifierDoesNotApplyToBombThrownAtOpponent() {
		assertFalse(injuryModifierApplies(new BombForSpp()));
	}

	@Test
	void injuryModifierDoesNotApplyToBomb() {
		assertFalse(injuryModifierApplies(new Bomb()));
	}

	private boolean injuryModifierApplies(InjuryType injuryType) {
		InjuryContext injuryContext = new InjuryContext();
		injuryContext.setInjuryType(injuryType);
		InjuryModifierContext context = new InjuryModifierContext(game, injuryContext, attacker, defender, false, false,
			false, false);
		InjuryModifier modifier = skill.getInjuryModifiers().get(0);
		return modifier.appliesToContext(context);
	}
}
