package com.qaryati.economy.api;

import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.domain.EconomicCategory;

import java.time.LocalDateTime;

public record EconomicActivityResponse(
        Long id,
        Long villageId,
        EconomicCategory category,
        String name,
        String description,
        Long sourceId,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static EconomicActivityResponse from(EconomicActivity a) {
        return new EconomicActivityResponse(a.getId(), a.getVillageId(), a.getCategory(), a.getName(),
                a.getDescription(), a.getSourceId(), a.getVersion(), a.getCreatedAt(), a.getUpdatedAt());
    }
}