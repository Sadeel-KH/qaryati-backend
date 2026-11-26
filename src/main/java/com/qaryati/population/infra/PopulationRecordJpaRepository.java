package com.qaryati.population.infra;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PopulationRecordJpaRepository extends JpaRepository<PopulationRecordEntity, Long> {

    List<PopulationRecordEntity> findByVillageIdOrderByReferenceYearAsc(Long villageId);
}