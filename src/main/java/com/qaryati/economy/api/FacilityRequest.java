package com.qaryati.economy.api;

import com.qaryati.economy.domain.FacilityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FacilityRequest(
        @NotNull Long villageId,
        @NotNull FacilityType facilityType,
        @NotBlank @Size(max = 200) String name,
        String description,
        Long sourceId) {
}