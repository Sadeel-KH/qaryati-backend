package com.qaryati.village.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.village.api.*;
import com.qaryati.village.domain.Village;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.domain.VillageRelation;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRelationRepository;
import com.qaryati.village.infra.VillageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.qaryati.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

import java.util.List;

@Service
public class VillageDetailsService {

    private final VillageRepository villages;
    private final VillageNameRepository names;
    private final VillageRelationRepository relations;

    public VillageDetailsService(VillageRepository villages, VillageNameRepository names,
                                 VillageRelationRepository relations) {
        this.villages = villages;
        this.names = names;
        this.relations = relations;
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
        return toResponse(names.save(n));
    }

    @Transactional
    @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)
    public void deleteName(Long villageId, Long nameId) {
        VillageName n = names.findById(nameId)
                .filter(x -> x.getVillage().getId().equals(villageId))
                .orElseThrow(() -> new ResourceNotFoundException("VillageName", nameId));
        names.delete(n);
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
        return toResponse(relations.save(rel));
    }

    @Transactional
    public void deleteRelation(Long villageId, Long relationId) {
        VillageRelation rel = relations.findById(relationId)
                .filter(x -> x.getVillage().getId().equals(villageId))
                .orElseThrow(() -> new ResourceNotFoundException("VillageRelation", relationId));
        relations.delete(rel);
    }

    // ---------- helpers ----------

    private Village requireVillage(Long id) {
        return villages.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Village", id));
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