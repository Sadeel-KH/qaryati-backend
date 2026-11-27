package com.qaryati.heritage.infra;

import com.qaryati.heritage.domain.HistoricalEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricalEventRepository extends JpaRepository<HistoricalEvent, Long> {

    Page<HistoricalEvent> findByVillageIdAndDeletedFalse(Long villageId, Pageable pageable);
}