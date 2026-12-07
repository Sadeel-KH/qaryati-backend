package com.qaryati.heritage.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.config.CacheConfig;
import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.api.HeritageItemResponse;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HeritageItemService {

    private final HeritageItemRepository repository;
    private final AuditService auditService;

    public HeritageItemService(HeritageItemRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Cacheable(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, key = "#villageId + '-' + #pageable")
    @Transactional(readOnly = true)
    public Page<HeritageItemResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HeritageItemResponse::from);
    }

    @Transactional(readOnly = true)
    public HeritageItemResponse get(Long id) {
        return HeritageItemResponse.from(findActive(id));
    }

    @CacheEvict(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, allEntries = true)
    @Transactional
    public HeritageItemResponse create(HeritageItemRequest request, String username) {
        HeritageItem item = new HeritageItem();
        apply(item, request);
        item.setCreatedBy(username);
        HeritageItem saved = repository.save(item);

        auditService.record(
                AuditEntityType.HERITAGE_ITEM,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                snapshot(saved));

        return HeritageItemResponse.from(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, allEntries = true)
    @Transactional
    public HeritageItemResponse update(Long id, HeritageItemRequest request) {
        HeritageItem item = findActive(id);
        // optional check: a client that sends its version is protected from overwriting newer edits
        if (request.version() != null && !request.version().equals(item.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Heritage item " + id + " was modified by someone else");
        }
        ObjectNode before = snapshot(item);
        apply(item, request);
        HeritageItem saved = repository.save(item);
        repository.flush(); // so the response carries the new version

        auditService.record(
                AuditEntityType.HERITAGE_ITEM,
                id,
                AuditAction.UPDATE,
                null,
                before,
                snapshot(saved));

        return HeritageItemResponse.from(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, allEntries = true)
    @Transactional
    public void delete(Long id) {
        HeritageItem item = findActive(id);
        ObjectNode before = snapshot(item);
        item.setDeleted(true);
        repository.save(item);

        auditService.record(
                AuditEntityType.HERITAGE_ITEM,
                id,
                AuditAction.DELETE,
                null,
                before,
                null);
    }

    private HeritageItem findActive(Long id) {
        return repository.findById(id)
                .filter(h -> !h.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Heritage item", id));
    }

    private void apply(HeritageItem item, HeritageItemRequest r) {
        item.setVillageId(r.villageId());
        item.setCategory(r.category());
        item.setName(r.name());
        item.setDescription(r.description());
        item.setSourceId(r.sourceId());
    }

    private static ObjectNode snapshot(HeritageItem h) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("id", h.getId());
        node.put("village_id", h.getVillageId());
        node.put("category", h.getCategory() == null ? null : h.getCategory().name());
        node.put("name", h.getName());
        node.put("description", h.getDescription());
        node.put("source_id", h.getSourceId());
        return node;
    }
}