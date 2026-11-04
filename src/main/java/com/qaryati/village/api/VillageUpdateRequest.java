package com.qaryati.village.api;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record VillageUpdateRequest(
        @NotBlank(message = "nameAr is required")
        @Size(max = 150) String nameAr,

        @Size(max = 150) String nameEn,

        String nameOrigin,

        @Size(max = 500) String nameOriginSource,

        @NotNull(message = "governorateId is required") Long governorateId,

        Long localAuthorityId,

        @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,

        @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,

        String locationDescription,

        Integer elevationM,

        @Positive(message = "areaDunums must be positive") BigDecimal areaDunums,

        String overview,

        @NotNull(message = "version is required") Long version) {
}