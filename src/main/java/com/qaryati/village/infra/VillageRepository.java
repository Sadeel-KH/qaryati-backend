package com.qaryati.village.infra;

import com.qaryati.village.domain.Village;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface VillageRepository
        extends JpaRepository<Village, Long>, JpaSpecificationExecutor<Village> {

    @EntityGraph(attributePaths = {"governorate", "localAuthority"})
    Optional<Village> findByIdAndDeletedFalse(Long id);
}