package com.qaryati.map.api;

import tools.jackson.databind.JsonNode;

public record MapGovernorateResponse(
        Long id,
        String nameAr,
        String nameEn,
        JsonNode geometry
) {
}