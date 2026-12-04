package com.qaryati.map.application;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.*;

class GovernorateBoundaryServiceTest {

    private final GovernorateBoundaryService service =
            new GovernorateBoundaryService(org.mockito.Mockito.mock(com.qaryati.village.infra.GovernorateRepository.class));

    @Test
    void readsAllSixteenPalestinianGovernorates() throws Exception {
        JsonNode geoJson = service.readBoundaries();

        assertEquals("FeatureCollection", geoJson.get("type").asText());
        assertEquals(16, geoJson.get("features").size());

        for (JsonNode feature : geoJson.get("features")) {
            assertTrue(feature.has("properties"));
            assertTrue(feature.get("properties").has("shapeISO"));
            assertTrue(feature.has("geometry"));
            assertFalse(feature.get("geometry").isNull());
        }
    }
}