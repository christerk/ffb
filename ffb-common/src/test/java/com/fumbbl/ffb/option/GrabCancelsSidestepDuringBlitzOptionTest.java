package com.fumbbl.ffb.option;

import com.fumbbl.ffb.factory.GameOptionFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrabCancelsSidestepDuringBlitzOptionTest {

	private final GameOptionFactory factory = new GameOptionFactory();

	@Test
	void isEnabledByDefault() {
		GameOptionBoolean option = createOption();

		assertTrue(option.isEnabled());
		assertFalse(option.isChanged());
	}

	@Test
	void canBeDisabled() {
		GameOptionBoolean option = createOption().setValue("false");

		assertFalse(option.isEnabled());
		assertTrue(option.isChanged());
	}

	private GameOptionBoolean createOption() {
		return (GameOptionBoolean) factory.createGameOption(GameOptionId.GRAB_CANCELS_SIDESTEP_DURING_BLITZ);
	}
}
