package com.fumbbl.ffb.server.model;

import com.fumbbl.ffb.injury.context.InjuryContext;
import com.fumbbl.ffb.model.Game;
import com.fumbbl.ffb.model.GameOptions;
import com.fumbbl.ffb.option.GameOptionId;
import com.fumbbl.ffb.option.GameOptionString;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InjuryTurnoverServiceTest {

	private final InjuryTurnoverService service = new InjuryTurnoverService();

	private Game game;
	private GameOptions options;

	@BeforeEach
	void setUp() {
		game = mock(Game.class);
		options = mock(GameOptions.class);
		when(game.getOptions()).thenReturn(options);
	}

	@Test
	void foulArmourBreakEndsTurnWhenAllArmourBreaksCauseTurnovers() {
		givenChainsawTurnover(GameOptionString.CHAINSAW_TURNOVER_ALL_AV_BREAKS);

		assertTrue(service.endsTurn(game, foulContext(), injury(true)));
	}

	@Test
	void foulArmourBreakDoesNotEndTurnWithOtherChainsawTurnoverOption() {
		givenChainsawTurnover(GameOptionString.CHAINSAW_TURNOVER_KICKBACK);

		assertFalse(service.endsTurn(game, foulContext(), injury(true)));
	}

	@Test
	void foulWithHoldingArmourDoesNotEndTurn() {
		givenChainsawTurnover(GameOptionString.CHAINSAW_TURNOVER_ALL_AV_BREAKS);

		assertFalse(service.endsTurn(game, foulContext(), injury(false)));
	}

	@Test
	void fixedRuleKeepsEndTurnFlag() {
		DropPlayerContext context = DropPlayerContextBuilder.builder().endTurn(true).build();

		assertTrue(service.endsTurn(game, context, injury(false)));
	}

	private DropPlayerContext foulContext() {
		return DropPlayerContextBuilder.builder().playerId("defender").alreadyDropped(true)
			.injuryTurnoverRule(InjuryTurnoverRule.FOUL_ARMOUR_BREAK).build();
	}

	private InjuryContext injury(boolean armourBroken) {
		InjuryContext injuryContext = new InjuryContext();
		injuryContext.setArmorBroken(armourBroken);
		return injuryContext;
	}

	private void givenChainsawTurnover(String value) {
		GameOptionString option = new GameOptionString(GameOptionId.CHAINSAW_TURNOVER);
		option.setValue(value);
		when(options.getOptionWithDefault(GameOptionId.CHAINSAW_TURNOVER)).thenReturn(option);
	}
}
