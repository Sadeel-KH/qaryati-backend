package com.qaryati.audit.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntry;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogMapper;
import com.qaryati.audit.infra.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final AuditActorProvider auditActorProvider;

    public AuditService(
            AuditLogRepository auditLogRepository,
            AuditActorProvider auditActorProvider) {
        this.auditLogRepository = auditLogRepository;
        this.auditActorProvider = auditActorProvider;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            AuditEntityType entityType,
            Long entityId,
            AuditAction action,
            Long changedBy,
            JsonNode before,
            JsonNode after) {
        Long actorId = changedBy != null
                ? changedBy
                : auditActorProvider.currentActorId().orElse(null);

        AuditEntry entry = new AuditEntry(
                null,
                entityType,
                entityId,
                action,
                actorId,
                before,
                after,
                null);
        auditLogRepository.save(AuditLogMapper.toEntity(entry));
    }
}
