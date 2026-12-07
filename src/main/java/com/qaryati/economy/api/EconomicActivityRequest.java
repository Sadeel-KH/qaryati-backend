package com.qaryati.economy.api;

import com.qaryati.economy.domain.EconomicCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EconomicActivityRequest(
        @NotNull Long villageId,
        @NotNull EconomicCategory category,
        @NotBlank @Size(max = 200) String name,
        String description,
        Long sourceId,
        // optional: when sent on update, it must match the stored version
        Long version) {

    public EconomicActivityRequest(Long villageId, EconomicCategory category, String name,
                                   String description, Long sourceId) {
        this(villageId, category, name, description, sourceId, null);
    }
}