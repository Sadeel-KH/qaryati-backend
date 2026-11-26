package com.qaryati.village.infra;

import com.qaryati.village.domain.LocalAuthority;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalAuthorityRepository extends JpaRepository<LocalAuthority, Long> {
}