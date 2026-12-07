package com.qaryati.population.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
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
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PopulationRecordServiceVerifyConstraintTest {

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
                populationRecords, villages, auditService, populationRecordSourceService);

        lenient().when(villages.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(mock(Village.class)));
        lenient().when(populationRecordSourceService.hasSources(1L))
                .thenReturn(true);
    }

    @Test
    void verify_concurrentVerificationViolatingUniqueIndex_throwsConflict() {
        when(populationRecords.findById(1L))
                .thenReturn(Optional.of(entityFrom(draftRecord())));
        when(populationRecords.save(any(PopulationRecordEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> service.verify(1L, 7L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("same time");

        verify(auditService, never()).record(
                any(), any(), eq(AuditAction.VERIFY), any(), any(), any());
    }

    @Test
    void verify_flushesSupersededRecordBeforeSavingTheNewVerifiedOne() {
        PopulationRecordEntity newRecord = entityFrom(draftRecord());

        PopulationRecord previousDomain = draftRecord();
        previousDomain.verify(6L, LocalDateTime.now());
        PopulationRecordEntity previousRecord = entityFrom(previousDomain);
        previousRecord.setId(2L);

        when(populationRecords.findById(1L)).thenReturn(Optional.of(newRecord));
        when(populationRecords.findByVillageIdAndReferenceYearAndStatus(
                1L, 2000, PopulationStatus.VERIFIED))
                .thenReturn(List.of(previousRecord));
        lenient().when(populationRecords.save(any(PopulationRecordEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.verify(1L, 7L);

        InOrder order = inOrder(populationRecords);
        order.verify(populationRecords).save(previousRecord);
        order.verify(populationRecords).flush();
        order.verify(populationRecords).save(newRecord);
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