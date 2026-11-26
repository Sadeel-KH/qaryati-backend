package com.qaryati.village.api;

import com.qaryati.village.domain.VillageNameType;

public record VillageNameResponse(Long id, String name, VillageNameType nameType,
                                  String language, String notes) {
}