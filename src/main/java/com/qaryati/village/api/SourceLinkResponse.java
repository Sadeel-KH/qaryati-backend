
package com.qaryati.village.api;

import java.time.LocalDateTime;

public record SourceLinkResponse(
        Long sourceId,
        String informationType,
        LocalDateTime linkedAt,
        String title,
        String organization,
        String url
) {}
