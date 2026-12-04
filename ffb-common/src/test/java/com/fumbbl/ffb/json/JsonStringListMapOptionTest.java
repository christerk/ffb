package com.fumbbl.ffb.json;

import com.eclipsesource.json.JsonObject;
import com.fumbbl.ffb.factory.IFactorySource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class JsonStringListMapOptionTest {

	private final JsonStringListMapOption option = new JsonStringListMapOption("map");
	private final IFactorySource source = mock(IFactorySource.class);

	@Test
	void emptyListSurvivesRoundTripAsEmptyList() {
		Map<String, List<String>> map = new HashMap<>();
		map.put("chomper", new ArrayList<>());

		Map<String, List<String>> result = roundTrip(map);

		assertNotNull(result.get("chomper"));
		assertTrue(result.get("chomper").isEmpty());
	}

	@Test
	void deserializedListsAreModifiable() {
		Map<String, List<String>> map = new HashMap<>();
		map.put("empty", new ArrayList<>());
		map.put("filled", new ArrayList<>(Arrays.asList("a", "b")));

		Map<String, List<String>> result = roundTrip(map);

		result.get("empty").add("c");
		result.get("filled").add("c");
		result.get("filled").remove("a");

		assertEquals(Arrays.asList("c"), result.get("empty"));
		assertEquals(Arrays.asList("b", "c"), result.get("filled"));
	}

	private Map<String, List<String>> roundTrip(Map<String, List<String>> map) {
		JsonObject jsonObject = new JsonObject();
		option.addTo(jsonObject, map);
		return option.getFrom(source, JsonObject.readFrom(jsonObject.toString()));
	}
}
