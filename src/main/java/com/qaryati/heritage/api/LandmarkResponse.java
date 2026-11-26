package com.qaryati.heritage.api;

import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LandmarkResponse(
        Long id,
        Long villageId,
        String nameAr,
        String nameEn,
        LandmarkType landmarkType,
        String description,
        BigDecimal latitude,
        BigDecimal longitude,
        Long sourceId,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static LandmarkResponse from(Landmark l) {
        return new LandmarkResponse(l.getId(), l.getVillageId(), l.getNameAr(), l.getNameEn(),
                l.getLandmarkType(), l.getDescription(), l.getLatitude(), l.getLongitude(),
                l.getSourceId(), l.getVersion(), l.getCreatedAt(), l.getUpdatedAt());
    }
}