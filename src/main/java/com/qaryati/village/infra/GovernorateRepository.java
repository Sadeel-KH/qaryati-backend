package com.qaryati.village.infra;

import com.qaryati.village.domain.Governorate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GovernorateRepository extends JpaRepository<Governorate, Long> {
}