package com.qaryati.audit.infra;

import com.qaryati.audit.domain.AuditEntry;

public final class AuditLogMapper {

    private AuditLogMapper() {
    }

    public static AuditEntry toDomain(AuditLogEntity entity) {
        if (entity == null) {
            return null;
        }

        return new AuditEntry(
                entity.getId(),
                entity.getEntityType(),
                entity.getEntityId(),
                entity.getAction(),
                entity.getChangedBy(),
                entity.getBeforeValue(),
                entity.getAfterValue(),
                entity.getChangedAt());
    }

    public static AuditLogEntity toEntity(AuditEntry entry) {
        if (entry == null) {
            return null;
        }

        AuditLogEntity entity = new AuditLogEntity();
        entity.setId(entry.id());
        entity.setEntityType(entry.entityType());
        entity.setEntityId(entry.entityId());
        entity.setAction(entry.action());
        entity.setChangedBy(entry.changedBy());
        entity.setBeforeValue(entry.beforeValue());
        entity.setAfterValue(entry.afterValue());
        return entity;
    }
}
