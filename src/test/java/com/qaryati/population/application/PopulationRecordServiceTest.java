
package com.qaryati.population.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordMapper;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.VillageRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class PopulationRecordServiceTest {

    @Mock
    private PopulationRecordJpaRepository populationRecords;

    @Mock
    private VillageRepository villages;

    @Mock
    private AuditService auditService;

    @Mock
    private PopulationRecordSourceService populationRecordSourceService;

    private PopulationRecordService service;

    @BeforeEach
    void setUp() {
        service = new PopulationRecordService(
                populationRecords,
                villages,
                auditService,
                populationRecordSourceService);

        lenient().when(villages.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(mock(Village.class)));

        lenient().when(populationRecordSourceService.hasSources(1L))
                .thenReturn(true);

        lenient().when(populationRecords.save(any(PopulationRecordEntity.class)))
                .thenAnswer(invocation -> {
                    PopulationRecordEntity entity = invocation.getArgument(0);
                    if (entity.getId() == null) {
                        entity.setId(42L);
                    }
                    return entity;
                });
    }

    @Test
    void createStoresAnUnreviewedDraft() {
        PopulationRecord saved = service.create(draftRecord());

        assertThat(saved.getStatus()).isEqualTo(PopulationStatus.DRAFT);
        assertThat(saved.getReviewedBy()).isNull();
        assertThat(saved.getReviewedAt()).isNull();
        assertThat(saved.getRejectionReason()).isNull();

        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);
        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD),
                eq(42L),
                eq(AuditAction.CREATE),
                isNull(),
                isNull(),
                after.capture());

        assertThat(after.getValue()).isEqualTo(JsonNodeFactory.instance.objectNode()
                .put("village_id", 1L)
                .put("population", 250L)
                .put("reference_year", 2000)
                .putNull("reference_date")
                .put("status", "DRAFT")
                .put("notes", "Census")
                .putNull("rejection_reason")
                .putNull("reviewed_by")
                .putNull("reviewed_at"));
    }

    @Test
    void createRejectsAReviewedRecord() {
        PopulationRecord verified = draftRecord();
        verified.verify(7L, LocalDateTime.now());

        assertThatThrownBy(() -> service.create(verified))
                .isInstanceOf(IllegalArgumentException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void updateChangesDraftFieldsAndPreservesReviewMetadata() {
        PopulationRecordEntity existing = entityFrom(draftRecord());
        when(populationRecords.findById(1L)).thenReturn(Optional.of(existing));

        PopulationRecord updated = service.update(1L, new PopulationRecord(
                null, 1L, 500L, 2001, LocalDate.of(2001, 1, 1),
                PopulationStatus.DRAFT, "Updated"));

        assertThat(updated.getPopulation()).isEqualTo(500L);
        assertThat(updated.getReferenceYear()).isEqualTo(2001);
        assertThat(updated.getStatus()).isEqualTo(PopulationStatus.DRAFT);
        assertThat(updated.getReviewedBy()).isNull();

        ArgumentCaptor<JsonNode> before = ArgumentCaptor.forClass(JsonNode.class);
        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD),
                eq(1L),
                eq(AuditAction.UPDATE),
                isNull(),
                before.capture(),
                after.capture());

        assertThat(before.getValue()).isEqualTo(JsonNodeFactory.instance.objectNode()
                .put("population", 250L)
                .put("reference_year", 2000)
                .putNull("reference_date")
                .put("notes", "Census"));

        assertThat(after.getValue()).isEqualTo(JsonNodeFactory.instance.objectNode()
                .put("population", 500L)
                .put("reference_year", 2001)
                .put("reference_date", "2001-01-01")
                .put("notes", "Updated"));
    }

    @Test
    void updateDoesNotAuditWhenNoEditableValuesChanged() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        service.update(1L, draftRecord());

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateRejectsReviewedRecords() {
        PopulationRecord verified = draftRecord();
        verified.verify(7L, LocalDateTime.now());

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(verified)));

        assertThatThrownBy(() -> service.update(1L, draftRecord()))
                .isInstanceOf(IllegalStateException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateRejectsRejectedRecords() {
        PopulationRecord rejected = draftRecord();
        rejected.reject("Invalid source", 7L, LocalDateTime.now());

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(rejected)));

        assertThatThrownBy(() -> service.update(1L, draftRecord()))
                .isInstanceOf(IllegalStateException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void updateCannotMoveRecordToAnotherVillage() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        assertThatThrownBy(() -> service.update(1L, new PopulationRecord(
                null, 2L, 300L, 2000, null, PopulationStatus.DRAFT, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot be moved");
    }

    @Test
    void verifyStoresReviewerAndTimestamp() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        PopulationRecord verified = service.verify(1L, 7L);

        assertThat(verified.getStatus()).isEqualTo(PopulationStatus.VERIFIED);
        assertThat(verified.getReviewedBy()).isEqualTo(7L);
        assertThat(verified.getReviewedAt()).isNotNull();
        assertThat(verified.getRejectionReason()).isNull();

        ArgumentCaptor<JsonNode> before = ArgumentCaptor.forClass(JsonNode.class);
        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD),
                eq(1L),
                eq(AuditAction.VERIFY),
                eq(7L),
                before.capture(),
                after.capture());

        assertThat(before.getValue()).isEqualTo(JsonNodeFactory.instance.objectNode()
                .put("status", "DRAFT")
                .putNull("rejection_reason")
                .putNull("reviewed_by")
                .putNull("reviewed_at"));

        assertThat(after.getValue().get("status").asText()).isEqualTo("VERIFIED");
        assertThat(after.getValue().get("rejection_reason").isNull()).isTrue();
        assertThat(after.getValue().get("reviewed_by").asLong()).isEqualTo(7L);
        assertThat(after.getValue().get("reviewed_at").asText()).isNotBlank();
    }

    @Test
    void verifySupersedesPreviousVerifiedRecordsForSameVillageAndYear() {
        PopulationRecordEntity newRecord = entityFrom(draftRecord());

        PopulationRecord previousDomainRecord = draftRecord();
        previousDomainRecord.verify(6L, LocalDateTime.now());

        PopulationRecordEntity previousRecord =
                entityFrom(previousDomainRecord);
        previousRecord.setId(2L);

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(newRecord));

        when(populationRecords.findByVillageIdAndReferenceYearAndStatus(
                1L, 2000, PopulationStatus.VERIFIED))
                .thenReturn(List.of(previousRecord));

        PopulationRecord result = service.verify(1L, 7L);

        assertThat(result.getStatus())
                .isEqualTo(PopulationStatus.VERIFIED);

        assertThat(previousRecord.getStatus())
                .isEqualTo(PopulationStatus.SUPERSEDED);

        verify(populationRecords).save(previousRecord);
        verify(populationRecords).save(newRecord);

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD),
                eq(2L),
                eq(AuditAction.UPDATE),
                eq(7L),
                any(),
                any());

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD),
                eq(1L),
                eq(AuditAction.VERIFY),
                eq(7L),
                any(),
                any());
    }

    @Test
    void verifyRejectsRecordWithoutSources() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        when(populationRecordSourceService.hasSources(1L))
                .thenReturn(false);

        assertThatThrownBy(() -> service.verify(1L, 7L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("source");

        verify(populationRecords, never())
                .save(any(PopulationRecordEntity.class));

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void verifyRejectsRepeatedReview() {
        PopulationRecord verified = draftRecord();
        verified.verify(7L, LocalDateTime.now());

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(verified)));

        assertThatThrownBy(() -> service.verify(1L, 8L))
                .isInstanceOf(IllegalStateException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void verifyRejectsRejectedRecords() {
        PopulationRecord rejected = draftRecord();
        rejected.reject("Invalid source", 7L, LocalDateTime.now());

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(rejected)));

        assertThatThrownBy(() -> service.verify(1L, 8L))
                .isInstanceOf(IllegalStateException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void rejectStoresReasonReviewerAndTimestamp() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        PopulationRecord rejected = service.reject(1L, "  Conflicting data  ", 7L);

        assertThat(rejected.getStatus()).isEqualTo(PopulationStatus.REJECTED);
        assertThat(rejected.getRejectionReason()).isEqualTo("Conflicting data");
        assertThat(rejected.getReviewedBy()).isEqualTo(7L);
        assertThat(rejected.getReviewedAt()).isNotNull();

        ArgumentCaptor<JsonNode> before = ArgumentCaptor.forClass(JsonNode.class);
        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD),
                eq(1L),
                eq(AuditAction.REJECT),
                eq(7L),
                before.capture(),
                after.capture());

        assertThat(before.getValue()).isEqualTo(JsonNodeFactory.instance.objectNode()
                .put("status", "DRAFT")
                .putNull("rejection_reason")
                .putNull("reviewed_by")
                .putNull("reviewed_at"));

        assertThat(after.getValue().get("status").asText()).isEqualTo("REJECTED");
        assertThat(after.getValue().get("rejection_reason").asText())
                .isEqualTo("Conflicting data");
        assertThat(after.getValue().get("reviewed_by").asLong()).isEqualTo(7L);
        assertThat(after.getValue().get("reviewed_at").asText()).isNotBlank();
    }

    @Test
    void rejectRequiresNonBlankReason() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        assertThatThrownBy(() -> service.reject(1L, "  ", 7L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reason");

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void rejectRequiresReviewerId() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        assertThatThrownBy(() -> service.reject(1L, "Invalid source", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Reviewer id");

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void rejectRejectsVerifiedRecords() {
        PopulationRecord verified = draftRecord();
        verified.verify(7L, LocalDateTime.now());

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(verified)));

        assertThatThrownBy(() -> service.reject(1L, "Invalid source", 8L))
                .isInstanceOf(IllegalStateException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void rejectDoesNotReviewAnAlreadyReviewedRecord() {
        PopulationRecord rejected = draftRecord();
        rejected.reject("Earlier reason", 7L, LocalDateTime.now());

        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(rejected)));

        assertThatThrownBy(() -> service.reject(1L, "Another reason", 8L))
                .isInstanceOf(IllegalStateException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    @Test
    void reviewRequiresVillageToExist() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        when(villages.findByIdAndDeletedFalse(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify(1L, 7L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(populationRecords, never()).save(any(PopulationRecordEntity.class));
    }

    // Newly added read-operation tests

    @Test
    void getByIdReturnsRecordWhenFound() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));

        PopulationRecord result = service.getById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPopulation()).isEqualTo(250L);
        assertThat(result.getStatus()).isEqualTo(PopulationStatus.DRAFT);
    }

    @Test
    void getByIdThrowsWhenRecordDoesNotExist() {
        when(populationRecords.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getByVillageIdThrowsWhenVillageDoesNotExist() {
        when(villages.findByIdAndDeletedFalse(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByVillageId(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private PopulationRecord draftRecord() {
        return new PopulationRecord(
                1L, 1L, 250L, 2000, null, PopulationStatus.DRAFT, "Census");
    }

    private PopulationRecordEntity entityFrom(PopulationRecord record) {
        PopulationRecordEntity entity = PopulationRecordMapper.toEntity(record);
        entity.setId(1L);
        entity.setVersion(0L);
        return entity;
    }
}
