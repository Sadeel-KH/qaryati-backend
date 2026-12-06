
package com.qaryati.population.infra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRecordSourceIdTest {

    @Test
    void constructor_setsBothIds() {
        PopulationRecordSourceId id =
                new PopulationRecordSourceId(1L, 2L);

        assertEquals(1L, id.getPopulationRecordId());
        assertEquals(2L, id.getSourceId());
    }

    @Test
    void defaultConstructor_createsEmptyId() {
        PopulationRecordSourceId id =
                new PopulationRecordSourceId();

        assertNotNull(id);
        assertNull(id.getPopulationRecordId());
        assertNull(id.getSourceId());
    }

    @Test
    void setters_updateBothIds() {
        PopulationRecordSourceId id =
                new PopulationRecordSourceId();

        id.setPopulationRecordId(10L);
        id.setSourceId(20L);

        assertEquals(10L, id.getPopulationRecordId());
        assertEquals(20L, id.getSourceId());
    }

    @Test
    void equals_returnsTrueForSameIds() {
        PopulationRecordSourceId first =
                new PopulationRecordSourceId(1L, 2L);

        PopulationRecordSourceId second =
                new PopulationRecordSourceId(1L, 2L);

        assertEquals(first, second);
    }

    @Test
    void equals_returnsFalseWhenPopulationRecordIdDiffers() {
        PopulationRecordSourceId first =
                new PopulationRecordSourceId(1L, 2L);

        PopulationRecordSourceId second =
                new PopulationRecordSourceId(3L, 2L);

        assertNotEquals(first, second);
    }

    @Test
    void equals_returnsFalseWhenSourceIdDiffers() {
        PopulationRecordSourceId first =
                new PopulationRecordSourceId(1L, 2L);

        PopulationRecordSourceId second =
                new PopulationRecordSourceId(1L, 3L);

        assertNotEquals(first, second);
    }

    @Test
    void equals_returnsTrueForSameObject() {
        PopulationRecordSourceId id =
                new PopulationRecordSourceId(1L, 2L);

        assertEquals(id, id);
    }

    @Test
    void equals_returnsFalseForNull() {
        PopulationRecordSourceId id =
                new PopulationRecordSourceId(1L, 2L);

        assertNotEquals(null, id);
    }

    @Test
    void hashCode_returnsSameValueForEqualObjects() {
        PopulationRecordSourceId first =
                new PopulationRecordSourceId(1L, 2L);

        PopulationRecordSourceId second =
                new PopulationRecordSourceId(1L, 2L);

        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void hashCode_changesWhenIdsDiffer() {
        PopulationRecordSourceId first =
                new PopulationRecordSourceId(1L, 2L);

        PopulationRecordSourceId second =
                new PopulationRecordSourceId(3L, 4L);

        assertNotEquals(first.hashCode(), second.hashCode());
    }
}
