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
        @NotNull Long sourceId) {
}