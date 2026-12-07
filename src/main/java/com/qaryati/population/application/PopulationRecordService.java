package com.qaryati.population.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordMapper;
import com.qaryati.village.infra.VillageRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PopulationRecordService {

    private final PopulationRecordJpaRepository populationRecords;
    private final VillageRepository villages;
    private final AuditService auditService;
    private final PopulationRecordSourceService populationRecordSourceService;

    public PopulationRecordService(
            PopulationRecordJpaRepository populationRecords,
            VillageRepository villages,
            AuditService auditService,
            PopulationRecordSourceService populationRecordSourceService) {
        this.populationRecords = populationRecords;
        this.villages = villages;
        this.auditService = auditService;
        this.populationRecordSourceService = populationRecordSourceService;
    }

    @Transactional
    public PopulationRecord create(PopulationRecord record) {
        record.ensureUnreviewedDraft();

        villages.findByIdAndDeletedFalse(record.getVillageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Village", record.getVillageId()));

        PopulationRecordEntity entity =
                PopulationRecordMapper.toEntity(record);
        entity.setId(null);

        PopulationRecordEntity saved =
                populationRecords.save(entity);

        auditService.record(
                AuditEntityType.POPULATION_RECORD,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                toCreateSnapshot(saved));

        return PopulationRecordMapper.toDomain(saved);
    }

    // Update an existing DRAFT population record
    @Transactional
    public PopulationRecord update(Long id, PopulationRecord updatedRecord) {
        updatedRecord.ensureUnreviewedDraft();

        PopulationRecordEntity existing = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        villages.findByIdAndDeletedFalse(existing.getVillageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Village", existing.getVillageId()));

        PopulationRecord record = PopulationRecordMapper.toDomain(existing);
        ObjectNode before = toEditableSnapshot(existing);

        record.updateDraft(
                updatedRecord.getVillageId(),
                updatedRecord.getPopulation(),
                updatedRecord.getReferenceYear(),
                updatedRecord.getReferenceDate(),
                updatedRecord.getNotes());

        PopulationRecordMapper.updateEditableFields(record, existing);

        PopulationRecordEntity saved = populationRecords.save(existing);
        ObjectNode after = toEditableSnapshot(saved);

        ObjectNode beforeChanges = JsonNodeFactory.instance.objectNode();
        ObjectNode afterChanges = JsonNodeFactory.instance.objectNode();

        copyChangedFields(before, after, beforeChanges, afterChanges);

        if (!afterChanges.isEmpty()) {
            auditService.record(
                    AuditEntityType.POPULATION_RECORD,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges);
        }

        return PopulationRecordMapper.toDomain(saved);
    }

    // Verify a DRAFT population record.
    // If another record is already VERIFIED for the same village/year,
    // mark the previous record as SUPERSEDED.
    @Transactional
    public PopulationRecord verify(Long id, Long reviewerId) {

        PopulationRecordEntity existing = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        villages.findByIdAndDeletedFalse(existing.getVillageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Village", existing.getVillageId()));

        // A population record must have at least one source before verification.
        if (!populationRecordSourceService.hasSources(id)) {
            throw new IllegalStateException(
                    "A population record must have at least one linked source before verification");
        }

        // Validate the transition on the domain object only. The entity is not changed yet.
        PopulationRecord record = PopulationRecordMapper.toDomain(existing);
        ObjectNode newRecordBefore = toReviewSnapshot(existing);

        record.verify(reviewerId, LocalDateTime.now());

        // Find previously VERIFIED records for the same village and year.
        List<PopulationRecordEntity> previousVerifiedRecords =
                populationRecords.findByVillageIdAndReferenceYearAndStatus(
                        existing.getVillageId(),
                        existing.getReferenceYear(),
                        PopulationStatus.VERIFIED);

        // Mark previous VERIFIED records as SUPERSEDED.
        for (PopulationRecordEntity previous : previousVerifiedRecords) {

            // Do not supersede the record being verified itself.
            if (previous.getId().equals(existing.getId())) {
                continue;
            }

            ObjectNode before = toReviewSnapshot(previous);

            previous.setStatus(PopulationStatus.SUPERSEDED);

            PopulationRecordEntity superseded =
                    populationRecords.save(previous);

            auditService.record(
                    AuditEntityType.POPULATION_RECORD,
                    superseded.getId(),
                    AuditAction.UPDATE,
                    reviewerId,
                    before,
                    toReviewSnapshot(superseded));
        }

        // Write SUPERSEDED to the database before this record becomes VERIFIED,
        // so the unique index on VERIFIED records is never violated by our own change.
        populationRecords.flush();

        PopulationRecordMapper.updateReviewFields(record, existing);

        PopulationRecordEntity saved;
        try {
            saved = populationRecords.save(existing);
            populationRecords.flush();
        } catch (DataIntegrityViolationException e) {
            // Another request verified a record for the same village and year at the same time.
            throw new IllegalStateException(
                    "Another population record for this village and year was verified at the same time. "
                            + "Please reload and try again", e);
        }

        auditService.record(
                AuditEntityType.POPULATION_RECORD,
                saved.getId(),
                AuditAction.VERIFY,
                reviewerId,
                newRecordBefore,
                toReviewSnapshot(saved));

        return PopulationRecordMapper.toDomain(saved);
    }

    // Reject a DRAFT population record
    @Transactional
    public PopulationRecord reject(
            Long id,
            String rejectionReason,
            Long reviewerId) {

        PopulationRecordEntity existing = populationRecords.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("PopulationRecord", id));

        villages.findByIdAndDeletedFalse(existing.getVillageId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Village", existing.getVillageId()));

        PopulationRecord record = PopulationRecordMapper.toDomain(existing);
        ObjectNode before = toReviewSnapshot(existing);

        record.reject(rejectionReason, reviewerId, LocalDateTime.now());
        PopulationRecordMapper.updateReviewFields(record, existing);

        PopulationRecordEntity saved = populationRecords.save(existing);

        auditService.record(
                AuditEntityType.POPULATION_RECORD,
                saved.getId(),
                AuditAction.REJECT,
                reviewerId,
                before,
                toReviewSnapshot(saved));

        return PopulationRecordMapper.toDomain(saved);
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
                .findPopulationHistoryNative(villageId)
                .stream()
                .map(PopulationRecordMapper::toDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<PopulationRecord> getByVillageId(Long villageId, Pageable pageable) {

        villages.findByIdAndDeletedFalse(villageId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Village", villageId));

        return populationRecords
                .findByVillageId(villageId, pageable)
                .map(PopulationRecordMapper::toDomain);
    }

    private static ObjectNode toCreateSnapshot(
            PopulationRecordEntity entity) {

        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();

        snapshot.put("village_id", entity.getVillageId());
        snapshot.put("population", entity.getPopulation());
        snapshot.put("reference_year", entity.getReferenceYear());

        putNullable(snapshot, "reference_date",
                entity.getReferenceDate() == null
                        ? null
                        : entity.getReferenceDate().toString());

        snapshot.put("status", entity.getStatus().name());

        putNullable(snapshot, "notes", entity.getNotes());
        putNullable(snapshot, "rejection_reason", entity.getRejectionReason());
        putNullable(snapshot, "reviewed_by", entity.getReviewedBy());

        putNullable(snapshot, "reviewed_at",
                entity.getReviewedAt() == null
                        ? null
                        : entity.getReviewedAt().toString());

        return snapshot;
    }

    private static ObjectNode toEditableSnapshot(
            PopulationRecordEntity entity) {

        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();

        snapshot.put("population", entity.getPopulation());
        snapshot.put("reference_year", entity.getReferenceYear());

        putNullable(snapshot, "reference_date",
                entity.getReferenceDate() == null
                        ? null
                        : entity.getReferenceDate().toString());

        putNullable(snapshot, "notes", entity.getNotes());

        return snapshot;
    }

    private static ObjectNode toReviewSnapshot(
            PopulationRecordEntity entity) {

        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();

        snapshot.put("status", entity.getStatus().name());
        putNullable(snapshot, "rejection_reason", entity.getRejectionReason());
        putNullable(snapshot, "reviewed_by", entity.getReviewedBy());

        putNullable(snapshot, "reviewed_at",
                entity.getReviewedAt() == null
                        ? null
                        : entity.getReviewedAt().toString());

        return snapshot;
    }

    private static void putNullable(
            ObjectNode target,
            String field,
            String value) {

        if (value == null) {
            target.putNull(field);
        } else {
            target.put(field, value);
        }
    }

    private static void putNullable(
            ObjectNode target,
            String field,
            Long value) {

        if (value == null) {
            target.putNull(field);
        } else {
            target.put(field, value);
        }
    }

    private static void copyChangedFields(
            ObjectNode before,
            ObjectNode after,
            ObjectNode beforeChanges,
            ObjectNode afterChanges) {

        before.fields().forEachRemaining(entry -> {
            String field = entry.getKey();
            JsonNode oldValue = entry.getValue();
            JsonNode newValue = after.get(field);

            if (!oldValue.equals(newValue)) {
                beforeChanges.set(field, oldValue);
                afterChanges.set(field, newValue);
            }
        });
    }
}