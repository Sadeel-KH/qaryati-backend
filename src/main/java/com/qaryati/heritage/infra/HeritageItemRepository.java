package com.qaryati.heritage.infra;

import com.qaryati.heritage.domain.HeritageItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HeritageItemRepository extends JpaRepository<HeritageItem, Long> {

    Page<HeritageItem> findByVillageIdAndDeletedFalse(Long villageId, Pageable pageable);
}