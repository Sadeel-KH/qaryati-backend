package com.qaryati.economy.api;

import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.domain.FacilityType;

import java.time.LocalDateTime;

public record FacilityResponse(
        Long id,
        Long villageId,
        FacilityType facilityType,
        String name,
        String description,
        Long sourceId,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static FacilityResponse from(Facility f) {
        return new FacilityResponse(f.getId(), f.getVillageId(), f.getFacilityType(), f.getName(),
                f.getDescription(), f.getSourceId(), f.getVersion(), f.getCreatedAt(), f.getUpdatedAt());
    }
}