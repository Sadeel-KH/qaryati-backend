package com.qaryati.village.api;

import com.qaryati.village.domain.VillageNameType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VillageNameRequest(
        @NotBlank(message = "name is required") @Size(max = 150) String name,
        @NotNull(message = "nameType is required") VillageNameType nameType,
        @Size(max = 10) String language,
        String notes) {
}