
package com.qaryati.population.infra;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PopulationRecordSourceRepository
        extends JpaRepository<PopulationRecordSourceEntity, PopulationRecordSourceId> {

    // Get all sources linked to a population record
    List<PopulationRecordSourceEntity> findByPopulationRecordId(Long populationRecordId);

    // Check if a population record has at least one linked source
    boolean existsByPopulationRecordId(Long populationRecordId);

    // Check if a specific source is already linked to a record
    boolean existsByPopulationRecordIdAndSourceId(
            Long populationRecordId,
            Long sourceId
    );

    // Remove a specific link
    void deleteByPopulationRecordIdAndSourceId(
            Long populationRecordId,
            Long sourceId
    );
}
