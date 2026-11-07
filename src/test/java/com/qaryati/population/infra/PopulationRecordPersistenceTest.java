package com.qaryati.population.infra;

import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class PopulationRecordPersistenceTest {

    @Autowired
    private PopulationRecordJpaRepository populationRecords;

    @Autowired
    private EntityManager entityManager;

    @Test
    void reviewMetadataPersistsAndOptimisticVersionIncrements() {
        LocalDateTime reviewedAt = LocalDateTime.of(2026, 11, 6, 12, 30);
        PopulationRecord rejected = new PopulationRecord(
                null,
                1L,
                2_500L,
                1997,
                LocalDate.of(1997, 12, 1),
                PopulationStatus.REJECTED,
                "Census",
                "Conflicting published count",
                42L,
                reviewedAt);

        PopulationRecordEntity saved = populationRecords.saveAndFlush(
                PopulationRecordMapper.toEntity(rejected));
        Long id = saved.getId();
        Long initialVersion = saved.getVersion();
        entityManager.clear();

        PopulationRecordEntity reloadedEntity = populationRecords.findById(id).orElseThrow();
        PopulationRecord reloaded = PopulationRecordMapper.toDomain(reloadedEntity);

        assertThat(reloaded.getRejectionReason()).isEqualTo("Conflicting published count");
        assertThat(reloaded.getReviewedBy()).isEqualTo(42L);
        assertThat(reloaded.getReviewedAt()).isEqualTo(reviewedAt);
        assertThat(reloadedEntity.getVersion()).isEqualTo(initialVersion);

        reloadedEntity.setNotes("Reviewed source details");
        PopulationRecordEntity updated = populationRecords.saveAndFlush(reloadedEntity);

        assertThat(updated.getVersion()).isEqualTo(initialVersion + 1);
        assertThat(updated.getReviewedBy()).isEqualTo(42L);
        assertThat(updated.getRejectionReason()).isEqualTo("Conflicting published count");
    }
}
