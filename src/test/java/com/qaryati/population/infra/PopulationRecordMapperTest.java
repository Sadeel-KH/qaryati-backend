
package com.qaryati.population.infra;

import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRecordMapperTest {

    @Test
    void toDomain_mapsAllFields() {
        PopulationRecordEntity entity = new PopulationRecordEntity();
        entity.setId(1L);
        entity.setVillageId(10L);
        entity.setPopulation(1500L);
        entity.setReferenceYear(2020);
        entity.setReferenceDate(LocalDate.of(2020, 6, 1));
        entity.setStatus(PopulationStatus.REJECTED);
        entity.setNotes("Census data");
        entity.setRejectionReason("Invalid source");
        entity.setReviewedBy(5L);
        entity.setReviewedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        PopulationRecord result = PopulationRecordMapper.toDomain(entity);

        assertEquals(1L, result.getId());
        assertEquals(10L, result.getVillageId());
        assertEquals(1500L, result.getPopulation());
        assertEquals(2020, result.getReferenceYear());
        assertEquals(LocalDate.of(2020, 6, 1), result.getReferenceDate());
        assertEquals(PopulationStatus.REJECTED, result.getStatus());
        assertEquals("Census data", result.getNotes());
        assertEquals("Invalid source", result.getRejectionReason());
        assertEquals(5L, result.getReviewedBy());
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 0), result.getReviewedAt());
    }

    @Test
    void toEntity_mapsAllFields() {
        PopulationRecord record = new PopulationRecord(
                1L, 10L, 1500L, 2020,
                LocalDate.of(2020, 6, 1),
                PopulationStatus.DRAFT,
                "Census data"
        );

        PopulationRecordEntity result = PopulationRecordMapper.toEntity(record);

        assertEquals(record.getId(), result.getId());
        assertEquals(record.getVillageId(), result.getVillageId());
        assertEquals(record.getPopulation(), result.getPopulation());
        assertEquals(record.getReferenceYear(), result.getReferenceYear());
        assertEquals(record.getReferenceDate(), result.getReferenceDate());
        assertEquals(record.getStatus(), result.getStatus());
        assertEquals(record.getNotes(), result.getNotes());
        assertNull(result.getRejectionReason());
        assertNull(result.getReviewedBy());
        assertNull(result.getReviewedAt());
    }

    @Test
    void updateEditableFields_updatesOnlyEditableFields() {
        PopulationRecordEntity entity = new PopulationRecordEntity();
        entity.setId(1L);
        entity.setVillageId(10L);
        entity.setPopulation(1000L);
        entity.setReferenceYear(2019);
        entity.setReferenceDate(LocalDate.of(2019, 1, 1));
        entity.setNotes("Old notes");
        entity.setStatus(PopulationStatus.REJECTED);
        entity.setRejectionReason("Old reason");
        entity.setReviewedBy(5L);

        PopulationRecord record = new PopulationRecord(
                1L, 10L, 2000L, 2020,
                LocalDate.of(2020, 6, 1),
                PopulationStatus.DRAFT,
                "New notes"
        );

        PopulationRecordMapper.updateEditableFields(record, entity);

        assertEquals(2000L, entity.getPopulation());
        assertEquals(2020, entity.getReferenceYear());
        assertEquals(LocalDate.of(2020, 6, 1), entity.getReferenceDate());
        assertEquals("New notes", entity.getNotes());

        assertEquals(PopulationStatus.REJECTED, entity.getStatus());
        assertEquals("Old reason", entity.getRejectionReason());
        assertEquals(5L, entity.getReviewedBy());
    }

    @Test
    void updateReviewFields_updatesOnlyReviewFields() {
        PopulationRecordEntity entity = new PopulationRecordEntity();
        entity.setPopulation(1500L);
        entity.setReferenceYear(2020);
        entity.setNotes("Original notes");

        LocalDateTime reviewedAt = LocalDateTime.of(2026, 1, 1, 10, 0);

        PopulationRecord record = new PopulationRecord(
                1L, 10L, 1500L, 2020,
                null,
                PopulationStatus.REJECTED,
                "Original notes",
                "Invalid source",
                7L,
                reviewedAt
        );

        PopulationRecordMapper.updateReviewFields(record, entity);

        assertEquals(PopulationStatus.REJECTED, entity.getStatus());
        assertEquals("Invalid source", entity.getRejectionReason());
        assertEquals(7L, entity.getReviewedBy());
        assertEquals(reviewedAt, entity.getReviewedAt());

        assertEquals(1500L, entity.getPopulation());
        assertEquals(2020, entity.getReferenceYear());
        assertEquals("Original notes", entity.getNotes());
    }
}
