package com.qaryati.heritage.api;

import com.qaryati.heritage.domain.HeritageCategory;
import com.qaryati.heritage.domain.HeritageItem;

import java.time.LocalDateTime;

public record HeritageItemResponse(
        Long id,
        Long villageId,
        HeritageCategory category,
        String name,
        String description,
        Long sourceId,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static HeritageItemResponse from(HeritageItem h) {
        return new HeritageItemResponse(h.getId(), h.getVillageId(), h.getCategory(), h.getName(),
                h.getDescription(), h.getSourceId(), h.getVersion(), h.getCreatedAt(), h.getUpdatedAt());
    }
}