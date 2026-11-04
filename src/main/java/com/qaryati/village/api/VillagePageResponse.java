package com.qaryati.village.api;

import java.util.List;

public record VillagePageResponse(
        List<VillageResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}