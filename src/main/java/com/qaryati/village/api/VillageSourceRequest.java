
package com.qaryati.village.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;

public record VillageSourceRequest(
        @NotNull @Positive Long sourceId,

        @NotNull
        @Pattern(
            regexp = "NAME_ORIGIN|OVERVIEW|LOCATION|GEOGRAPHY|OTHER"
        )
        String informationType
) {}
