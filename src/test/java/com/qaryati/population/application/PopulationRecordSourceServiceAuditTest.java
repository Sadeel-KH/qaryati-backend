package com.qaryati.population.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordSourceRepository;
import com.qaryati.provenance.infra.SourceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PopulationRecordSourceServiceAuditTest {

    @Mock
    private PopulationRecordSourceRepository links;

    @Mock
    private PopulationRecordJpaRepository populationRecords;

    @Mock
    private SourceRepository sources;

    @Mock
    private AuditService auditService;

    private PopulationRecordSourceService service;

    @BeforeEach
    void setUp() {
        service = new PopulationRecordSourceService(
                links, populationRecords, sources, auditService);
    }

    @Test
    void linkSource_writesUpdateAudit() {
        when(populationRecords.existsById(4L)).thenReturn(true);
        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(false);

        service.linkSource(4L, 8L);

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD), eq(4L), eq(AuditAction.UPDATE),
                isNull(), any(), any());
    }

    @Test
    void unlinkSource_writesUpdateAudit() {
        PopulationRecordEntity record = mock(PopulationRecordEntity.class);
        when(record.getStatus()).thenReturn(PopulationStatus.DRAFT);
        when(populationRecords.findById(4L)).thenReturn(Optional.of(record));
        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(true);

        service.unlinkSource(4L, 8L);

        verify(auditService).record(
                eq(AuditEntityType.POPULATION_RECORD), eq(4L), eq(AuditAction.UPDATE),
                isNull(), any(), any());
    }

    @Test
    void unlinkSource_rejectedDeletion_writesNoAudit() {
        PopulationRecordEntity record = mock(PopulationRecordEntity.class);
        when(populationRecords.findById(4L)).thenReturn(Optional.of(record));
        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(false);

        assertThatThrownBy(() -> service.unlinkSource(4L, 8L))
                .isInstanceOf(IllegalArgumentException.class);

        verify(auditService, never()).record(
                any(AuditEntityType.class), anyLong(), any(AuditAction.class),
                any(), any(), any());
    }
}