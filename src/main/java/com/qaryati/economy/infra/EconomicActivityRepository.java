package com.qaryati.economy.infra;

import com.qaryati.economy.domain.EconomicActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EconomicActivityRepository extends JpaRepository<EconomicActivity, Long> {

    Page<EconomicActivity> findByVillageIdAndDeletedFalse(Long villageId, Pageable pageable);
}