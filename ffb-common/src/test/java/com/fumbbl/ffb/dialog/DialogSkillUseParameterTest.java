package com.fumbbl.ffb.dialog;

import com.eclipsesource.json.Json;
import com.eclipsesource.json.JsonObject;
import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.factory.DialogIdFactory;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.factory.SkillFactory;
import com.fumbbl.ffb.factory.SkillUseFactory;
import com.fumbbl.ffb.json.IJsonOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogSkillUseParameterTest {

	private static final FieldCoordinate COORDINATE = new FieldCoordinate(10, 7);

	private IFactorySource source;

	@BeforeEach
	void setUp() {
		source = mock(IFactorySource.class);
		when(source.forContext(any())).thenReturn(source);
		when(source.getFactory(FactoryType.Factory.DIALOG_ID)).thenReturn(new DialogIdFactory());
		when(source.getFactory(FactoryType.Factory.SKILL)).thenReturn(mock(SkillFactory.class));
		when(source.getFactory(FactoryType.Factory.SKILL_USE)).thenReturn(mock(SkillUseFactory.class));
	}

	@Test
	void thrownPlayerCoordinateSurvivesJsonRoundTrip() {
		assertEquals(COORDINATE, reload(parameter(COORDINATE).toJsonValue()).getThrownPlayerCoordinate());
	}

	@Test
	void thrownPlayerCoordinateIsOptional() {
		JsonObject jsonObject = parameter(null).toJsonValue();

		assertFalse(IJsonOption.PLAYER_COORDINATE.isDefinedIn(jsonObject));
		assertNull(reload(jsonObject).getThrownPlayerCoordinate());
		assertNull(((DialogSkillUseParameter) parameter(null).transform()).getThrownPlayerCoordinate());
	}

	@Test
	void thrownPlayerCoordinateIsMirroredForTheAwayCoach() {
		DialogSkillUseParameter transformed = (DialogSkillUseParameter) parameter(COORDINATE).transform();

		assertEquals(COORDINATE.transform(), transformed.getThrownPlayerCoordinate());
	}

	private DialogSkillUseParameter parameter(FieldCoordinate coordinate) {
		return new DialogSkillUseParameter("thrower", null, 0, null, null, null, true, null, null, coordinate);
	}

	private DialogSkillUseParameter reload(JsonObject jsonObject) {
		return new DialogSkillUseParameter().initFrom(source, Json.parse(jsonObject.toString()));
	}
}
