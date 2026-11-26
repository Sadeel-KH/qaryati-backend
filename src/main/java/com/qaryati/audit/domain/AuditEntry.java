package com.qaryati.audit.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;

public record AuditEntry(
        Long id,
        AuditEntityType entityType,
        Long entityId,
        AuditAction action,
        Long changedBy,
        JsonNode beforeValue,
        JsonNode afterValue,
        LocalDateTime changedAt) {
}
