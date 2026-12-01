
package com.qaryati.village.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VillageNameSourceRequest(
        @NotNull @Positive Long sourceId
) {}
