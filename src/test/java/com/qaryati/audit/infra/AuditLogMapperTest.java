
package com.qaryati.audit.infra;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.domain.AuditEntry;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AuditLogMapperTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void toDomain_mapsAllFields() throws Exception {
        JsonNode before = objectMapper.readTree("""
                {"population": 100}
                """);

        JsonNode after = objectMapper.readTree("""
                {"population": 150}
                """);

        LocalDateTime changedAt = LocalDateTime.of(2026, 12, 1, 10, 30);

        AuditLogEntity entity = new AuditLogEntity();
        entity.setId(1L);
        entity.setEntityType(AuditEntityType.POPULATION_RECORD);
        entity.setEntityId(7L);
        entity.setAction(AuditAction.UPDATE);
        entity.setChangedBy(5L);
        entity.setBeforeValue(before);
        entity.setAfterValue(after);
        entity.setChangedAt(changedAt);

        AuditEntry result = AuditLogMapper.toDomain(entity);

        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(AuditEntityType.POPULATION_RECORD, result.entityType());
        assertEquals(7L, result.entityId());
        assertEquals(AuditAction.UPDATE, result.action());
        assertEquals(5L, result.changedBy());
        assertEquals(before, result.beforeValue());
        assertEquals(after, result.afterValue());
        assertEquals(changedAt, result.changedAt());
    }

    @Test
    void toDomain_returnsNullWhenEntityIsNull() {
        assertNull(AuditLogMapper.toDomain(null));
    }

    @Test
    void toEntity_mapsAllWritableFields() throws Exception {
        JsonNode before = objectMapper.readTree("""
                {"status": "DRAFT"}
                """);

        JsonNode after = objectMapper.readTree("""
                {"status": "VERIFIED"}
                """);

        AuditEntry entry = new AuditEntry(
                1L,
                AuditEntityType.POPULATION_RECORD,
                7L,
                AuditAction.UPDATE,
                5L,
                before,
                after,
                null
        );

        AuditLogEntity result = AuditLogMapper.toEntity(entry);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(AuditEntityType.POPULATION_RECORD, result.getEntityType());
        assertEquals(7L, result.getEntityId());
        assertEquals(AuditAction.UPDATE, result.getAction());
        assertEquals(5L, result.getChangedBy());
        assertEquals(before, result.getBeforeValue());
        assertEquals(after, result.getAfterValue());
        assertNull(result.getChangedAt());
    }

    @Test
    void toEntity_returnsNullWhenEntryIsNull() {
        assertNull(AuditLogMapper.toEntity(null));
    }
}
