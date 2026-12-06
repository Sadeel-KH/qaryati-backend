package com.qaryati.heritage.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HistoricalEventRequest(
        @NotNull Long villageId,
        @NotBlank @Size(max = 250) String title,
        String description,
        @Min(-3000) @Max(2100) Integer eventYear,
        @NotNull Long sourceId,
        // optional: when sent on update, it must match the stored version
        Long version) {

    public HistoricalEventRequest(
            Long villageId,
            String title,
            String description,
            Integer eventYear,
            Long sourceId) {
        this(villageId, title, description, eventYear, sourceId, null);
    }
}