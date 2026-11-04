package com.qaryati.village.infra;

import com.qaryati.village.domain.VillageName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VillageNameRepository extends JpaRepository<VillageName, Long> {
    List<VillageName> findByVillageIdOrderByNameAsc(Long villageId);
}