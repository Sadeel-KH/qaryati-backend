package com.qaryati.heritage.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.config.CacheConfig;
import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.api.LandmarkResponse;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.infra.LandmarkRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LandmarkService {

    private final LandmarkRepository repository;
    private final AuditService auditService;

    public LandmarkService(LandmarkRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Cacheable(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, key = "#villageId + '-' + #pageable")
    @Transactional(readOnly = true)
    public Page<LandmarkResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(LandmarkResponse::from);
    }

    @Transactional(readOnly = true)
    public LandmarkResponse get(Long id) {
        return LandmarkResponse.from(findActive(id));
    }

    @CacheEvict(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, allEntries = true)
    @Transactional
    public LandmarkResponse create(LandmarkRequest request, String username) {
        Landmark landmark = new Landmark();
        apply(landmark, request);
        landmark.setCreatedBy(username);
        Landmark saved = repository.save(landmark);

        auditService.record(
                AuditEntityType.LANDMARK,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                snapshot(saved));

        return LandmarkResponse.from(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, allEntries = true)
    @Transactional
    public LandmarkResponse update(Long id, LandmarkRequest request) {
        Landmark landmark = findActive(id);
        // optional check: a client that sends its version is protected from overwriting newer edits
        if (request.version() != null && !request.version().equals(landmark.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Landmark " + id + " was modified by someone else");
        }
        ObjectNode before = snapshot(landmark);
        apply(landmark, request);
        Landmark saved = repository.save(landmark);
        repository.flush(); // so the response carries the new version

        auditService.record(
                AuditEntityType.LANDMARK,
                id,
                AuditAction.UPDATE,
                null,
                before,
                snapshot(saved));

        return LandmarkResponse.from(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, allEntries = true)
    @Transactional
    public void delete(Long id) {
        Landmark landmark = findActive(id);
        ObjectNode before = snapshot(landmark);
        landmark.setDeleted(true); // soft delete
        repository.save(landmark);

        auditService.record(
                AuditEntityType.LANDMARK,
                id,
                AuditAction.DELETE,
                null,
                before,
                null);
    }

    private Landmark findActive(Long id) {
        return repository.findById(id)
                .filter(l -> !l.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Landmark", id));
    }

    private void apply(Landmark landmark, LandmarkRequest r) {
        landmark.setVillageId(r.villageId());
        landmark.setNameAr(r.nameAr());
        landmark.setNameEn(r.nameEn());
        landmark.setLandmarkType(r.landmarkType());
        landmark.setDescription(r.description());
        landmark.setLatitude(r.latitude());
        landmark.setLongitude(r.longitude());
        landmark.setSourceId(r.sourceId());
    }

    private static ObjectNode snapshot(Landmark l) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("id", l.getId());
        node.put("village_id", l.getVillageId());
        node.put("name_ar", l.getNameAr());
        node.put("name_en", l.getNameEn());
        node.put("landmark_type", l.getLandmarkType() == null ? null : l.getLandmarkType().name());
        node.put("description", l.getDescription());
        node.put("latitude", l.getLatitude());
        node.put("longitude", l.getLongitude());
        node.put("source_id", l.getSourceId());
        return node;
    }
}