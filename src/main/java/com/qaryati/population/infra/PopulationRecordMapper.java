package com.qaryati.population.infra;

import com.qaryati.population.domain.PopulationRecord;

public class PopulationRecordMapper {

    private PopulationRecordMapper() {
    }

    public static PopulationRecord toDomain(PopulationRecordEntity entity) {
        return new PopulationRecord(
                entity.getId(),
                entity.getVillageId(),
                entity.getPopulation(),
                entity.getReferenceYear(),
                entity.getReferenceDate(),
                entity.getStatus(),
                entity.getNotes(),
                entity.getRejectionReason(),
                entity.getReviewedBy(),
                entity.getReviewedAt()
        );
    }

    public static PopulationRecordEntity toEntity(PopulationRecord record) {
        PopulationRecordEntity entity = new PopulationRecordEntity();
        entity.setId(record.getId());
        entity.setVillageId(record.getVillageId());
        entity.setPopulation(record.getPopulation());
        entity.setReferenceYear(record.getReferenceYear());
        entity.setReferenceDate(record.getReferenceDate());
        entity.setStatus(record.getStatus());
        entity.setNotes(record.getNotes());
        entity.setRejectionReason(record.getRejectionReason());
        entity.setReviewedBy(record.getReviewedBy());
        entity.setReviewedAt(record.getReviewedAt());
        return entity;
    }

    public static void updateEditableFields(
            PopulationRecord record,
            PopulationRecordEntity entity
    ) {
        entity.setPopulation(record.getPopulation());
        entity.setReferenceYear(record.getReferenceYear());
        entity.setReferenceDate(record.getReferenceDate());
        entity.setNotes(record.getNotes());
    }

    public static void updateReviewFields(
            PopulationRecord record,
            PopulationRecordEntity entity
    ) {
        entity.setStatus(record.getStatus());
        entity.setRejectionReason(record.getRejectionReason());
        entity.setReviewedBy(record.getReviewedBy());
        entity.setReviewedAt(record.getReviewedAt());
    }
}