package com.qaryati.population.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PopulationRecordTest {

    @Test
    void newRecordIsDraftByDefault() {
        PopulationRecord record = new PopulationRecord();
        assertEquals(PopulationStatus.DRAFT, record.getStatus());
    }

    @Test
    void validRecordIsAccepted() {
        PopulationRecord record = new PopulationRecord(
                null, 1L, 2500L, 1997, LocalDate.of(1997, 12, 1),
                PopulationStatus.DRAFT, "Census");

        assertEquals(2500L, record.getPopulation());
        assertEquals(1997, record.getReferenceYear());
    }

    @Test
    void negativePopulationIsRejected() {
        PopulationRecord record = new PopulationRecord();
        assertThrows(IllegalArgumentException.class, () -> record.setPopulation(-1L));
    }

    @Test
    void zeroPopulationIsAccepted() {
        PopulationRecord record = new PopulationRecord();
        record.setPopulation(0L);
        assertEquals(0L, record.getPopulation());
    }

    @Test
    void yearBefore1800IsRejected() {
        PopulationRecord record = new PopulationRecord();
        assertThrows(IllegalArgumentException.class, () -> record.setReferenceYear(1799));
    }

    @Test
    void yearAfter2100IsRejected() {
        PopulationRecord record = new PopulationRecord();
        assertThrows(IllegalArgumentException.class, () -> record.setReferenceYear(2101));
    }

    @Test
    void nullStatusIsRejected() {
        PopulationRecord record = new PopulationRecord();
        assertThrows(IllegalArgumentException.class, () -> record.setStatus(null));
    }
}