package com.qaryati.heritage.api;

import com.qaryati.heritage.domain.HistoricalEvent;

import java.time.LocalDateTime;

public record HistoricalEventResponse(
        Long id,
        Long villageId,
        String title,
        String description,
        Integer eventYear,
        Long sourceId,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static HistoricalEventResponse from(HistoricalEvent e) {
        return new HistoricalEventResponse(e.getId(), e.getVillageId(), e.getTitle(), e.getDescription(),
                e.getEventYear(), e.getSourceId(), e.getVersion(), e.getCreatedAt(), e.getUpdatedAt());
    }
}