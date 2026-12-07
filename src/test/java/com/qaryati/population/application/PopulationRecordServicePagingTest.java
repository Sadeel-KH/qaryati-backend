package com.qaryati.population.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordMapper;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PopulationRecordServicePagingTest {

    @Mock PopulationRecordJpaRepository populationRecords;
    @Mock VillageRepository villages;
    @Mock AuditService auditService;
    @Mock PopulationRecordSourceService populationRecordSourceService;

    PopulationRecordService service;

    @BeforeEach
    void setUp() {
        service = new PopulationRecordService(
                populationRecords, villages, auditService, populationRecordSourceService);
    }

    private PopulationRecordEntity entity(long id, long population) {
        PopulationRecordEntity e = PopulationRecordMapper.toEntity(new PopulationRecord(
                id, 1L, population, 2000, null, PopulationStatus.DRAFT, "n"));
        e.setId(id);
        return e;
    }

    @Test
    void getByVillageId_paged_returnsMappedPage() {
        Pageable pageable = PageRequest.of(0, 20);
        // the service only checks that the village exists, so any non-empty Optional works
        doReturn(Optional.of(new Object())).when(villages).findByIdAndDeletedFalse(1L);
        when(populationRecords.findByVillageId(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(entity(1L, 100L), entity(2L, 200L)), pageable, 2));

        Page<PopulationRecord> result = service.getByVillageId(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(PopulationRecord::getPopulation)
                .containsExactly(100L, 200L);
    }

    @Test
    void getByVillageId_paged_unknownVillage_throwsNotFound() {
        Pageable pageable = PageRequest.of(0, 20);
        when(villages.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByVillageId(99L, pageable))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(populationRecords, never()).findByVillageId(any(), any());
    }
}