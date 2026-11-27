package com.qaryati.economy.infra;

import com.qaryati.economy.domain.Facility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacilityRepository extends JpaRepository<Facility, Long> {

    Page<Facility> findByVillageIdAndDeletedFalse(Long villageId, Pageable pageable);
}