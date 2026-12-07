package com.qaryati.village.application;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.config.CacheConfig;
import com.qaryati.village.api.*;
import com.qaryati.village.domain.Village;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.domain.VillageRelation;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRelationRepository;
import com.qaryati.village.infra.VillageRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VillageDetailsService {

    private final VillageRepository villages;
    private final VillageNameRepository names;
    private final VillageRelationRepository relations;
    private final AuditService auditService;

    public VillageDetailsService(VillageRepository villages, VillageNameRepository names,
                                 VillageRelationRepository relations, AuditService auditService) {
        this.villages = villages;
        this.names = names;
        this.relations = relations;
        this.auditService = auditService;
    }

    // ---------- names ----------

    @Transactional(readOnly = true)
    public List<VillageNameResponse> listNames(Long villageId) {
        requireVillage(villageId);
        return names.findByVillageIdOrderByNameAsc(villageId).stream().map(this::toResponse).toList();
    }

    @Transactional
    @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)
    public VillageNameResponse addName(Long villageId, VillageNameRequest r) {
        Village v = requireVillage(villageId);
        VillageName n = new VillageName();
        n.setVillage(v);
        n.setName(r.name().trim());
        n.setNameType(r.nameType());
        n.setLanguage(r.language());
        n.setNotes(r.notes());

        ObjectNode before = namesSnapshot(villageId);
        VillageName saved = names.save(n);
        recordUpdate(villageId, before, namesSnapshot(villageId));
        return toResponse(saved);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)
    public void deleteName(Long villageId, Long nameId) {
        VillageName n = names.findById(nameId)
                .filter(x -> x.getVillage().getId().equals(villageId))
                .orElseThrow(() -> new ResourceNotFoundException("VillageName", nameId));

        ObjectNode before = namesSnapshot(villageId);
        names.delete(n);
        recordUpdate(villageId, before, namesSnapshot(villageId));
    }

    // ---------- relations ----------

    @Transactional(readOnly = true)
    public List<VillageRelationResponse> listRelations(Long villageId) {
        requireVillage(villageId);
        return relations.findByVillageId(villageId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public VillageRelationResponse addRelation(Long villageId, VillageRelationRequest r) {
        Village v = requireVillage(villageId);
        boolean hasVillage = r.relatedVillageId() != null;
        boolean hasName = r.relatedPlaceName() != null && !r.relatedPlaceName().isBlank();
        if (!hasVillage && !hasName) {
            throw new IllegalArgumentException("relatedVillageId or relatedPlaceName is required");
        }
        if (hasVillage && r.relatedVillageId().equals(villageId)) {
            throw new IllegalArgumentException("A village cannot be related to itself");
        }
        VillageRelation rel = new VillageRelation();
        rel.setVillage(v);
        if (hasVillage) {
            rel.setRelatedVillage(requireVillage(r.relatedVillageId()));
        }
        rel.setRelatedPlaceName(hasName ? r.relatedPlaceName().trim() : null);
        rel.setRelationType(r.relationType());
        rel.setDistanceKm(r.distanceKm());

        ObjectNode before = relationsSnapshot(villageId);
        VillageRelation saved = relations.save(rel);
        recordUpdate(villageId, before, relationsSnapshot(villageId));
        return toResponse(saved);
    }

    @Transactional
    public void deleteRelation(Long villageId, Long relationId) {
        VillageRelation rel = relations.findById(relationId)
                .filter(x -> x.getVillage().getId().equals(villageId))
                .orElseThrow(() -> new ResourceNotFoundException("VillageRelation", relationId));

        ObjectNode before = relationsSnapshot(villageId);
        relations.delete(rel);
        recordUpdate(villageId, before, relationsSnapshot(villageId));
    }

    // ---------- helpers ----------

    private Village requireVillage(Long id) {
        return villages.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Village", id));
    }

    private void recordUpdate(Long villageId, ObjectNode before, ObjectNode after) {
        auditService.record(
                AuditEntityType.VILLAGE,
                villageId,
                AuditAction.UPDATE,
                null,
                before,
                after);
    }

    private ObjectNode namesSnapshot(Long villageId) {
        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
        ArrayNode array = snapshot.putArray("names");
        for (VillageName n : names.findByVillageIdOrderByNameAsc(villageId)) {
            ObjectNode item = array.addObject();
            item.put("id", n.getId());
            item.put("name", n.getName());
            item.put("name_type", n.getNameType() == null ? null : n.getNameType().name());
            item.put("language", n.getLanguage());
            item.put("notes", n.getNotes());
        }
        return snapshot;
    }

    private ObjectNode relationsSnapshot(Long villageId) {
        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
        ArrayNode array = snapshot.putArray("relations");
        for (VillageRelation r : relations.findByVillageId(villageId)) {
            ObjectNode item = array.addObject();
            item.put("id", r.getId());
            if (r.getRelatedVillage() == null) {
                item.putNull("related_village_id");
            } else {
                item.put("related_village_id", r.getRelatedVillage().getId());
            }
            item.put("related_place_name", r.getRelatedPlaceName());
            item.put("relation_type", r.getRelationType() == null ? null : r.getRelationType().name());
            item.put("distance_km", r.getDistanceKm() == null ? null : r.getDistanceKm().toString());
        }
        return snapshot;
    }

    private VillageNameResponse toResponse(VillageName n) {
        return new VillageNameResponse(n.getId(), n.getName(), n.getNameType(),
                n.getLanguage(), n.getNotes());
    }

    private VillageRelationResponse toResponse(VillageRelation r) {
        return new VillageRelationResponse(r.getId(),
                r.getRelatedVillage() == null ? null : r.getRelatedVillage().getId(),
                r.getRelatedPlaceName(), r.getRelationType(), r.getDistanceKm());
    }
}