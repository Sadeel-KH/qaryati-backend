
package com.qaryati.village.application;

import com.qaryati.village.api.*;
import com.qaryati.village.infra.*;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;

import java.util.List;

@Service
public class VillageSourceService {

    private final VillageSourceRepository villageSources;
private final VillageNameSourceRepository nameSources;
private final JdbcTemplate jdbc;
private final AuditService auditService;

public VillageSourceService(
        VillageSourceRepository villageSources,
        VillageNameSourceRepository nameSources,
        JdbcTemplate jdbc,
        AuditService auditService
) {
    this.villageSources = villageSources;
    this.nameSources = nameSources;
    this.jdbc = jdbc;
    this.auditService = auditService;
}

    private boolean exists(String sql, Object... args) {
        Integer count = jdbc.queryForObject(sql, Integer.class, args);
        return count != null && count > 0;
    }

    private void verifyVillage(Long villageId) {
        if (!exists(
                "SELECT COUNT(*) FROM village WHERE id = ? AND deleted = false",
                villageId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Village not found"
            );
        }
    }

    private void verifyName(Long villageId, Long nameId) {
        verifyVillage(villageId);

        if (!exists(
                "SELECT COUNT(*) FROM village_name WHERE id = ? AND village_id = ?",
                nameId, villageId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Village name not found"
            );
        }
    }

    private void verifySource(Long sourceId) {
        if (!exists(
                "SELECT COUNT(*) FROM sources WHERE id = ?",
                sourceId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Source not found"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<SourceLinkResponse> getVillageSources(Long villageId) {
        verifyVillage(villageId);

        return jdbc.query("""
                SELECT l.source_id, l.information_type, l.linked_at,
                       s.title, s.organization, s.url
                FROM village_sources l
                JOIN sources s ON s.id = l.source_id
                WHERE l.village_id = ?
                ORDER BY l.information_type, l.source_id
                """,
                (rs, row) -> new SourceLinkResponse(
                        rs.getLong("source_id"),
                        rs.getString("information_type"),
                        rs.getTimestamp("linked_at").toLocalDateTime(),
                        rs.getString("title"),
                        rs.getString("organization"),
                        rs.getString("url")
                ),
                villageId
        );
    }

    @Transactional
    public SourceLinkResponse addVillageSource(
            Long villageId, VillageSourceRequest request
    ) {
        verifyVillage(villageId);
        verifySource(request.sourceId());

        var key = new VillageSourceId(
                villageId,
                request.sourceId(),
                request.informationType()
        );

        if (villageSources.existsById(key)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Source link already exists"
            );
        }

        try {
            villageSources.saveAndFlush(new VillageSourceEntity(
                    villageId,
                    request.sourceId(),
                    request.informationType()
            ));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Cannot create source link", ex
            );
        }
        auditService.record(
        AuditEntityType.VILLAGE,
        villageId,
        AuditAction.CREATE,
        null,
        null,
        villageSourceSnapshot(
                villageId,
                request.sourceId(),
                request.informationType()
        )
);

        return getVillageSources(villageId).stream()
                .filter(link ->
                        link.sourceId().equals(request.sourceId())
                        && link.informationType()
                               .equals(request.informationType()))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public void removeVillageSource(
            Long villageId, Long sourceId, String informationType
    ) {
        verifyVillage(villageId);

        var key = new VillageSourceId(
                villageId, sourceId, informationType
        );

        if (!villageSources.existsById(key)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Source link not found"
            );
        }

       ObjectNode before = villageSourceSnapshot(
        villageId,
        sourceId,
        informationType
);

villageSources.deleteById(key);
villageSources.flush();

auditService.record(
        AuditEntityType.VILLAGE,
        villageId,
        AuditAction.DELETE,
        null,
        before,
        null
);
    }

    @Transactional(readOnly = true)
    public List<SourceLinkResponse> getNameSources(
            Long villageId, Long nameId
    ) {
        verifyName(villageId, nameId);

        return jdbc.query("""
                SELECT l.source_id, l.linked_at,
                       s.title, s.organization, s.url
                FROM village_name_sources l
                JOIN sources s ON s.id = l.source_id
                WHERE l.village_name_id = ?
                ORDER BY l.source_id
                """,
                (rs, row) -> new SourceLinkResponse(
                        rs.getLong("source_id"),
                        null,
                        rs.getTimestamp("linked_at").toLocalDateTime(),
                        rs.getString("title"),
                        rs.getString("organization"),
                        rs.getString("url")
                ),
                nameId
        );
    }

    @Transactional
    public SourceLinkResponse addNameSource(
            Long villageId,
            Long nameId,
            VillageNameSourceRequest request
    ) {
        verifyName(villageId, nameId);
        verifySource(request.sourceId());

        var key = new VillageNameSourceId(
                nameId, request.sourceId()
        );

        if (nameSources.existsById(key)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Source link already exists"
            );
        }

        try {
            nameSources.saveAndFlush(new VillageNameSourceEntity(
                    nameId, request.sourceId()
            ));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Cannot create source link", ex
            );
        }
        auditService.record(
        AuditEntityType.VILLAGE,
        villageId,
        AuditAction.CREATE,
        null,
        null,
        nameSourceSnapshot(
                villageId,
                nameId,
                request.sourceId()
        )
);

        return getNameSources(villageId, nameId).stream()
                .filter(link ->
                        link.sourceId().equals(request.sourceId()))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public void removeNameSource(
            Long villageId, Long nameId, Long sourceId
    ) {
        verifyName(villageId, nameId);

        var key = new VillageNameSourceId(nameId, sourceId);

        if (!nameSources.existsById(key)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Source link not found"
            );
        }

        ObjectNode before = nameSourceSnapshot(
        villageId,
        nameId,
        sourceId
);

nameSources.deleteById(key);
nameSources.flush();

auditService.record(
        AuditEntityType.VILLAGE,
        villageId,
        AuditAction.DELETE,
        null,
        before,
        null
);
    }
    private ObjectNode villageSourceSnapshot(
        Long villageId,
        Long sourceId,
        String informationType
) {
    ObjectNode snapshot = JsonNodeFactory.instance.objectNode();

    snapshot.put("relation_type", "VILLAGE_SOURCE");
    snapshot.put("village_id", villageId);
    snapshot.put("source_id", sourceId);
    snapshot.put("information_type", informationType);

    return snapshot;
}

private ObjectNode nameSourceSnapshot(
        Long villageId,
        Long nameId,
        Long sourceId
) {
    ObjectNode snapshot = JsonNodeFactory.instance.objectNode();

    snapshot.put("relation_type", "VILLAGE_NAME_SOURCE");
    snapshot.put("village_id", villageId);
    snapshot.put("village_name_id", nameId);
    snapshot.put("source_id", sourceId);

    return snapshot;
}
}
