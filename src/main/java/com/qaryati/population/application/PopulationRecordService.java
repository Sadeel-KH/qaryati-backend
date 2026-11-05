
package com.qaryati.population.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordMapper;
import com.qaryati.village.infra.VillageRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PopulationRecordService {

    private final PopulationRecordJpaRepository populationRecords;
    private final VillageRepository villages;

    public PopulationRecordService(
            PopulationRecordJpaRepository populationRecords,
            VillageRepository villages) {
        this.populationRecords = populationRecords;
        this.villages = villages;
    }

    @Transactional
    public PopulationRecord create(PopulationRecord record) {

        villages.findByIdAndDeletedFalse(record.getVillageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Village", record.getVillageId()));

        PopulationRecordEntity entity =
                PopulationRecordMapper.toEntity(record);

        PopulationRecordEntity saved =
                populationRecords.save(entity);

        return PopulationRecordMapper.toDomain(saved);
    }

    // Update an existing DRAFT population record
    @Transactional
    public PopulationRecord update(Long id, PopulationRecord updatedRecord) {

        PopulationRecordEntity existing = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        if (existing.getStatus() != PopulationStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only DRAFT population records can be updated");
        }

        if (!existing.getVillageId().equals(updatedRecord.getVillageId())) {
            throw new IllegalArgumentException(
                    "A population record cannot be moved to another village");
        }

        villages.findByIdAndDeletedFalse(existing.getVillageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Village", existing.getVillageId()));

        existing.setPopulation(updatedRecord.getPopulation());
        existing.setReferenceYear(updatedRecord.getReferenceYear());
        existing.setReferenceDate(updatedRecord.getReferenceDate());
        existing.setNotes(updatedRecord.getNotes());

        return PopulationRecordMapper.toDomain(
                populationRecords.save(existing));
    }

    
    // Verify a DRAFT population record
    @Transactional
    public PopulationRecord verify(Long id) {

        PopulationRecordEntity existing = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        if (existing.getStatus() != PopulationStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only DRAFT population records can be verified");
        }

        existing.setStatus(PopulationStatus.VERIFIED);

        return PopulationRecordMapper.toDomain(
                populationRecords.save(existing));
    }

    // Reject a DRAFT population record
    @Transactional
    public PopulationRecord reject(Long id) {

        PopulationRecordEntity existing = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        if (existing.getStatus() != PopulationStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only DRAFT population records can be rejected");
        }

        existing.setStatus(PopulationStatus.REJECTED);

        return PopulationRecordMapper.toDomain(
                populationRecords.save(existing));
    }

    @Transactional(readOnly = true)
    public PopulationRecord getById(Long id) {

        PopulationRecordEntity entity = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        return PopulationRecordMapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public List<PopulationRecord> getByVillageId(Long villageId) {

        villages.findByIdAndDeletedFalse(villageId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Village", villageId));

        return populationRecords
                .findByVillageIdOrderByReferenceYearAsc(villageId)
                .stream()
                .map(PopulationRecordMapper::toDomain)
                .toList();
    }
}
