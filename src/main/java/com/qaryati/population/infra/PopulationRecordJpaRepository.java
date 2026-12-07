
package com.qaryati.population.infra;

import com.qaryati.population.domain.PopulationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PopulationRecordJpaRepository
        extends JpaRepository<PopulationRecordEntity, Long> {

    // Existing JPA query - kept for compatibility
    List<PopulationRecordEntity> findByVillageIdOrderByReferenceYearAsc(
            Long villageId
    );

    // Native SQL query for retrieving population history
    @Query(value = """
            SELECT *
            FROM population_records
            WHERE village_id = :villageId
            ORDER BY reference_year ASC
            """, nativeQuery = true)
    List<PopulationRecordEntity> findPopulationHistoryNative(
            @Param("villageId") Long villageId
    );
    @Query(value = """
        SELECT *
        FROM population_records
        WHERE village_id = :villageId
        ORDER BY reference_year ASC, id ASC
        """,
        countQuery = """
        SELECT COUNT(*)
        FROM population_records
        WHERE village_id = :villageId
        """,
        nativeQuery = true)
Page<PopulationRecordEntity> findPopulationHistoryNative(
        @Param("villageId") Long villageId,
        Pageable pageable
);

    // Find records that are currently VERIFIED for the same village and year
    List<PopulationRecordEntity> findByVillageIdAndReferenceYearAndStatus(
            Long villageId,
            Integer referenceYear,
            PopulationStatus status
    );
}
