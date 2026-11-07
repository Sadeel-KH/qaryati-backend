package com.qaryati.population.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
        assertThrows(IllegalArgumentException.class, () -> new PopulationRecord(
                null, 1L, 10L, 2000, null, null, null));
    }

    @Test
    void rejectedRecordRequiresReasonAndReviewMetadata() {
        PopulationRecord record = draftRecord();

        assertThrows(IllegalArgumentException.class,
                () -> record.reject("  ", 9L, LocalDateTime.now()));
        assertThrows(IllegalArgumentException.class,
                () -> record.reject("Incorrect source", null, LocalDateTime.now()));
        assertThrows(IllegalArgumentException.class,
                () -> record.reject("Incorrect source", 9L, null));
    }

    @Test
    void rejectingDraftStoresTrimmedReasonAndReviewerMetadata() {
        PopulationRecord record = draftRecord();
        LocalDateTime reviewedAt = LocalDateTime.now();

        record.reject("  Conflicting source  ", 9L, reviewedAt);

        assertEquals(PopulationStatus.REJECTED, record.getStatus());
        assertEquals("Conflicting source", record.getRejectionReason());
        assertEquals(9L, record.getReviewedBy());
        assertEquals(reviewedAt, record.getReviewedAt());
    }

    @Test
    void verifyingDraftStoresReviewerMetadataWithoutRejectionReason() {
        PopulationRecord record = draftRecord();
        LocalDateTime reviewedAt = LocalDateTime.now();

        record.verify(9L, reviewedAt);

        assertEquals(PopulationStatus.VERIFIED, record.getStatus());
        assertEquals(9L, record.getReviewedBy());
        assertEquals(reviewedAt, record.getReviewedAt());
        assertEquals(null, record.getRejectionReason());
    }

    @Test
    void reviewedRecordCannotBeUpdatedOrReviewedAgain() {
        PopulationRecord record = draftRecord();
        record.verify(9L, LocalDateTime.now());

        assertThrows(IllegalStateException.class,
                () -> record.updateDraft(1L, 300L, 2000, null, null));
        assertThrows(IllegalStateException.class,
                () -> record.verify(10L, LocalDateTime.now()));
        assertThrows(IllegalStateException.class,
                () -> record.reject("Reason", 10L, LocalDateTime.now()));
    }

    @Test
    void draftCannotBeMovedToAnotherVillage() {
        PopulationRecord record = draftRecord();

        assertThrows(IllegalArgumentException.class,
                () -> record.updateDraft(2L, 300L, 2000, null, null));
        assertThrows(IllegalArgumentException.class, () -> record.setVillageId(2L));
    }

    @Test
    void constructorRejectsInconsistentReviewMetadata() {
        assertThrows(IllegalArgumentException.class, () ->
                new PopulationRecord(
                        1L, 1L, 200L, 2000, null, PopulationStatus.DRAFT,
                        null, null, 9L, LocalDateTime.now()));
        assertThrows(IllegalArgumentException.class, () ->
                new PopulationRecord(
                        1L, 1L, 200L, 2000, null, PopulationStatus.VERIFIED,
                        null, "Wrongly rejected", 9L, LocalDateTime.now()));
        assertThrows(IllegalArgumentException.class, () ->
                new PopulationRecord(
                        1L, 1L, 200L, 2000, null, PopulationStatus.REJECTED,
                        null, null, 9L, LocalDateTime.now()));
    }

    private PopulationRecord draftRecord() {
        return new PopulationRecord(
                1L, 1L, 200L, 2000, null, PopulationStatus.DRAFT, null);
    }
}