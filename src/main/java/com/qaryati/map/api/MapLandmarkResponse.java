package com.qaryati.map.api;

import com.qaryati.heritage.domain.LandmarkType;
import java.math.BigDecimal;

public record MapLandmarkResponse(
        Long id,
        Long villageId,
        String nameAr,
        String nameEn,
        LandmarkType landmarkType,
        BigDecimal latitude,
        BigDecimal longitude
) {
}