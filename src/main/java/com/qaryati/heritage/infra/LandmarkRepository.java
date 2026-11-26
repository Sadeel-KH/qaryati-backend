package com.qaryati.heritage.infra;

import com.qaryati.heritage.domain.Landmark;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LandmarkRepository extends JpaRepository<Landmark, Long> {

    Page<Landmark> findByVillageIdAndDeletedFalse(Long villageId, Pageable pageable);
}