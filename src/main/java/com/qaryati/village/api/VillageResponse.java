package com.qaryati.village.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VillageResponse(
        Long id,
        String nameAr,
        String nameEn,
        String nameOrigin,
        String nameOriginSource,
        Long governorateId,
        String governorateNameAr,
        Long localAuthorityId,
        BigDecimal latitude,
        BigDecimal longitude,
        String locationDescription,
        Integer elevationM,
        BigDecimal areaDunums,
        String overview,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}