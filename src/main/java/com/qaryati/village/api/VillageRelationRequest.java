package com.qaryati.village.api;

import com.qaryati.village.domain.RelationType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record VillageRelationRequest(
        Long relatedVillageId,
        @Size(max = 150) String relatedPlaceName,
        @NotNull(message = "relationType is required") RelationType relationType,
        @DecimalMin(value = "0.0", message = "distanceKm must be >= 0") BigDecimal distanceKm) {
}