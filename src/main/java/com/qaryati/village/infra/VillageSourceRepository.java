
package com.qaryati.village.infra;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VillageSourceRepository
        extends JpaRepository<VillageSourceEntity, VillageSourceId> {
}
