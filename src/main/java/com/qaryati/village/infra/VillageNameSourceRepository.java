
package com.qaryati.village.infra;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VillageNameSourceRepository
        extends JpaRepository<VillageNameSourceEntity, VillageNameSourceId> {
}
