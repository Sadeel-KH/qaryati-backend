package com.qaryati.village.api;

import com.qaryati.village.domain.RelationType;

import java.math.BigDecimal;

public record VillageRelationResponse(Long id, Long relatedVillageId, String relatedPlaceName,
                                      RelationType relationType, BigDecimal distanceKm) {
}