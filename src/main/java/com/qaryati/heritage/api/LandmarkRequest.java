package com.qaryati.heritage.api;

import com.qaryati.heritage.domain.LandmarkType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record LandmarkRequest(
        @NotNull Long villageId,
        @NotBlank @Size(max = 200) String nameAr,
        @Size(max = 200) String nameEn,
        @NotNull LandmarkType landmarkType,
        String description,
        @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
        Long sourceId,
        // optional: when sent on update, it must match the stored version
        Long version) {

    public LandmarkRequest(
            Long villageId,
            String nameAr,
            String nameEn,
            LandmarkType landmarkType,
            String description,
            BigDecimal latitude,
            BigDecimal longitude,
            Long sourceId) {
        this(villageId, nameAr, nameEn, landmarkType, description,
                latitude, longitude, sourceId, null);
    }
}