package com.fumbbl.ffb.dialog;

import com.eclipsesource.json.Json;
import com.eclipsesource.json.JsonObject;
import com.fumbbl.ffb.ApothecaryType;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.PlayerState;
import com.fumbbl.ffb.bb2020.InjuryDescription;
import com.fumbbl.ffb.factory.DialogIdFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.InducementTypeFactory;
import com.fumbbl.ffb.factory.SeriousInjuryFactory;
import com.fumbbl.ffb.inducement.InducementType;
import com.fumbbl.ffb.inducement.bb2025.InducementCollection;
import com.fumbbl.ffb.json.IJsonOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The knockout reserve inducement offered in the apothecary dialogs is optional in the JSON, so dialog parameters
 * saved or sent without it still load.
 */
class DialogUseApothecaryParameterJsonTest {

	private static final PlayerState KNOCKED_OUT = new PlayerState(PlayerState.KNOCKED_OUT);

	private IFactorySource source;
	private InducementType pastries;

	@BeforeEach
	void setUp() {
		pastries = new InducementCollection().getTypes().stream()
			.filter(type -> "bretonnianPastries".equals(type.getName()))
			.findFirst()
			.orElseThrow(() -> new AssertionError("bretonnianPastries missing from BB2025 inducements"));
		InducementTypeFactory inducementTypeFactory = mock(InducementTypeFactory.class);
		when(inducementTypeFactory.forName("bretonnianPastries")).thenReturn(pastries);
		source = mock(IFactorySource.class);
		when(source.forContext(any())).thenReturn(source);
		when(source.getFactory(FactoryType.Factory.INDUCEMENT_TYPE)).thenReturn(inducementTypeFactory);
		when(source.getFactory(FactoryType.Factory.DIALOG_ID)).thenReturn(new DialogIdFactory());
		when(source.getFactory(FactoryType.Factory.SERIOUS_INJURY)).thenReturn(mock(SeriousInjuryFactory.class));
	}

	@Test
	void legacyApothecaryDialogWithoutInducementLoadsWithoutPastries() {
		JsonObject legacy = new DialogUseApothecaryParameter("player1", KNOCKED_OUT, null,
			Collections.singletonList(ApothecaryType.TEAM)).toJsonValue();
		assertFalse(IJsonOption.INDUCEMENT_TYPE.isDefinedIn(legacy));

		DialogUseApothecaryParameter loaded = new DialogUseApothecaryParameter().initFrom(source, reparse(legacy));

		assertEquals("player1", loaded.getPlayerId());
		assertEquals(Collections.singletonList(ApothecaryType.TEAM), loaded.getApothecaryTypes());
		assertNull(loaded.getKnockoutReserveInducement());
	}

	@Test
	void apothecaryDialogWithPastriesSurvivesJsonRoundTrip() {
		DialogUseApothecaryParameter parameter = new DialogUseApothecaryParameter("player1", KNOCKED_OUT, null,
			Arrays.asList(ApothecaryType.TEAM, ApothecaryType.PLAGUE), pastries);

		DialogUseApothecaryParameter loaded =
			new DialogUseApothecaryParameter().initFrom(source, reparse(parameter.toJsonValue()));

		assertEquals(Arrays.asList(ApothecaryType.TEAM, ApothecaryType.PLAGUE), loaded.getApothecaryTypes());
		assertSame(pastries, loaded.getKnockoutReserveInducement());
		assertSame(pastries, ((DialogUseApothecaryParameter) parameter.transform()).getKnockoutReserveInducement());
	}

	@Test
	void legacyInjuryDescriptionWithoutInducementLoadsWithoutPastries() {
		JsonObject legacy = new InjuryDescription("player1", KNOCKED_OUT, null,
			Collections.singletonList(ApothecaryType.WANDERING)).toJsonValue();
		assertFalse(IJsonOption.INDUCEMENT_TYPE.isDefinedIn(legacy));

		InjuryDescription loaded = new InjuryDescription().initFrom(source, reparse(legacy));

		assertEquals("player1", loaded.getPlayerId());
		assertEquals(Collections.singletonList(ApothecaryType.WANDERING), loaded.getApothecaryTypes());
		assertNull(loaded.getKnockoutReserveInducement());
	}

	@Test
	void injuryDescriptionWithPastriesSurvivesJsonRoundTrip() {
		InjuryDescription description = new InjuryDescription("player1", KNOCKED_OUT, null, Collections.emptyList(),
			pastries);

		InjuryDescription loaded = new InjuryDescription().initFrom(source, reparse(description.toJsonValue()));

		assertEquals(Collections.emptyList(), loaded.getApothecaryTypes());
		assertSame(pastries, loaded.getKnockoutReserveInducement());
	}

	private JsonObject reparse(JsonObject jsonObject) {
		return Json.parse(jsonObject.toString()).asObject();
	}
}
