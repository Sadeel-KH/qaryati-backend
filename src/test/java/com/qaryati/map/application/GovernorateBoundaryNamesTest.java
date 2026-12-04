package com.qaryati.map.application;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GovernorateBoundaryNamesTest {

    @Test
    void allBoundariesHaveUniqueDatabaseNames() throws Exception {
        JsonNode boundaries =
                new GovernorateBoundaryService(org.mockito.Mockito.mock(com.qaryati.village.infra.GovernorateRepository.class)).readBoundaries();

        Set<String> names = new HashSet<>();

        for (JsonNode feature : boundaries.get("features")) {
            String shapeIso = feature.get("properties")
                    .get("shapeISO").asText();

            String databaseName =
                    GovernorateBoundaryNames.databaseName(shapeIso);

            assertNotNull(databaseName,
                    "Missing mapping for " + shapeIso);

            assertTrue(names.add(databaseName),
                    "Duplicate mapping for " + databaseName);
        }

        assertEquals(16, names.size());
    }
}