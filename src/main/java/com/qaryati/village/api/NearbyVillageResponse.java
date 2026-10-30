package com.qaryati.village.api;

import java.math.BigDecimal;

public record NearbyVillageResponse(Long id, String nameAr, String nameEn, BigDecimal distanceKm) {
}