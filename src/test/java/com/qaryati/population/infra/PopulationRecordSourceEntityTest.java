
package com.qaryati.population.infra;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRecordSourceEntityTest {

    @Test
    void constructor_setsIdsAndLinkedAt() {
        LocalDateTime before = LocalDateTime.now();

        PopulationRecordSourceEntity entity =
                new PopulationRecordSourceEntity(1L, 2L);

        LocalDateTime after = LocalDateTime.now();

        assertEquals(1L, entity.getPopulationRecordId());
        assertEquals(2L, entity.getSourceId());

        assertNotNull(entity.getLinkedAt());
        assertFalse(entity.getLinkedAt().isBefore(before));
        assertFalse(entity.getLinkedAt().isAfter(after));
    }

    @Test
    void defaultConstructor_createsEntity() {
        PopulationRecordSourceEntity entity =
                new PopulationRecordSourceEntity();

        assertNotNull(entity);
        assertNull(entity.getPopulationRecordId());
        assertNull(entity.getSourceId());
        assertNull(entity.getLinkedAt());
    }

    @Test
    void setters_updateEntityFields() {
        PopulationRecordSourceEntity entity =
                new PopulationRecordSourceEntity();

        LocalDateTime linkedAt =
                LocalDateTime.of(2026, 12, 1, 10, 30);

        entity.setPopulationRecordId(10L);
        entity.setSourceId(20L);
        entity.setLinkedAt(linkedAt);

        assertEquals(10L, entity.getPopulationRecordId());
        assertEquals(20L, entity.getSourceId());
        assertEquals(linkedAt, entity.getLinkedAt());
    }

    @Test
    void constructor_doesNotChangeIds() {
        PopulationRecordSourceEntity entity =
                new PopulationRecordSourceEntity(15L, 25L);

        assertEquals(15L, entity.getPopulationRecordId());
        assertEquals(25L, entity.getSourceId());
    }
}
