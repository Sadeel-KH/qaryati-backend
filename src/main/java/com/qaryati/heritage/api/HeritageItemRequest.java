package com.qaryati.heritage.api;

import com.qaryati.heritage.domain.HeritageCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HeritageItemRequest(
        @NotNull Long villageId,
        @NotNull HeritageCategory category,
        @NotBlank @Size(max = 200) String name,
        String description,
        Long sourceId,
        // optional: when sent on update, it must match the stored version
        Long version) {

    public HeritageItemRequest(
            Long villageId,
            HeritageCategory category,
            String name,
            String description,
            Long sourceId) {
        this(villageId, category, name, description, sourceId, null);
    }
}