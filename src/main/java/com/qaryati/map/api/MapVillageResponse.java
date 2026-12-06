package com.qaryati.map.api;

import java.math.BigDecimal;

public record MapVillageResponse(
        Long id,
        String nameAr,
        String nameEn,
        Long governorateId,
        String governorateNameAr,
        BigDecimal latitude,
        BigDecimal longitude
) {
}