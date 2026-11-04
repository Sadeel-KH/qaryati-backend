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
                entity.getNotes()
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
        return entity;
    }
}