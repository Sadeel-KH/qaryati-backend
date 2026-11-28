package com.qaryati.population.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordMapper;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.VillageRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DataJpaTest
@ActiveProfiles("test")
@Import(PopulationRecordService.class)
class PopulationRecordAuditRollbackTest {

    @Autowired
    private PopulationRecordService populationRecordService;

    @Autowired
    private PopulationRecordJpaRepository populationRecords;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private AuditService auditService;

    @MockitoBean
    private VillageRepository villages;

    @MockitoBean
     private PopulationRecordSourceService populationRecordSourceService;


    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackPopulationUpdate() {
        when(villages.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(mock(Village.class)));
        PopulationRecordEntity original = PopulationRecordMapper.toEntity(
                new PopulationRecord(
                        null, 1L, 250L, 2000, null, PopulationStatus.DRAFT, "Original"));
        PopulationRecordEntity saved = populationRecords.saveAndFlush(original);

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.POPULATION_RECORD),
                        eq(saved.getId()),
                        eq(AuditAction.UPDATE),
                        eq(null),
                        any(),
                        any());

        assertThatThrownBy(() -> populationRecordService.update(
                saved.getId(),
                new com.qaryati.population.domain.PopulationRecord(
                        null, 1L, 500L, 2001, null, PopulationStatus.DRAFT, "Updated")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();
        PopulationRecordEntity unchanged = populationRecords.findById(saved.getId())
                .orElseThrow();
        assertThat(unchanged.getPopulation()).isEqualTo(250L);
        assertThat(unchanged.getReferenceYear()).isEqualTo(2000);
        assertThat(unchanged.getNotes()).isEqualTo("Original");
    }
}
