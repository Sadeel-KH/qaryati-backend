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
        Long sourceId,
        // optional: when sent on update, it must match the stored version
        Long version) {

    public FacilityRequest(Long villageId, FacilityType facilityType, String name,
                           String description, Long sourceId) {
        this(villageId, facilityType, name, description, sourceId, null);
    }
}