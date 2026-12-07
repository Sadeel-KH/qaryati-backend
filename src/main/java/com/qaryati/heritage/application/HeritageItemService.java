
package com.qaryati.heritage.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.api.HeritageItemResponse;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class HeritageItemService {

    private final HeritageItemRepository repository;
    private final AuditService auditService;

    public HeritageItemService(
            HeritageItemRepository repository,
            AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<HeritageItemResponse> listByVillage(
            Long villageId, Pageable pageable) {

        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HeritageItemResponse::from);
    }

    @Transactional(readOnly = true)
    public HeritageItemResponse get(Long id) {
        return HeritageItemResponse.from(findActive(id));
    }

    @Transactional
    public HeritageItemResponse create(
            HeritageItemRequest request, String username) {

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
                snapshot(saved)
        );

        return HeritageItemResponse.from(saved);
    }

    @Transactional
    public HeritageItemResponse update(
            Long id, HeritageItemRequest request) {

        HeritageItem item = findActive(id);
        ObjectNode before = snapshot(item);

        apply(item, request);

        HeritageItem saved = repository.save(item);
        ObjectNode after = snapshot(saved);

        ObjectNode beforeChanges =
                JsonNodeFactory.instance.objectNode();
        ObjectNode afterChanges =
                JsonNodeFactory.instance.objectNode();

        Iterator<Map.Entry<String, JsonNode>> fields = before.fields();

        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            JsonNode newValue = after.get(field.getKey());

            if (!field.getValue().equals(newValue)) {
                beforeChanges.set(field.getKey(), field.getValue());
                afterChanges.set(field.getKey(), newValue);
            }
        }

        if (!afterChanges.isEmpty()) {
            auditService.record(
                    AuditEntityType.HERITAGE_ITEM,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges
            );
        }

        return HeritageItemResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        HeritageItem item = findActive(id);
        ObjectNode before = snapshot(item);

        item.setDeleted(true);
        HeritageItem saved = repository.save(item);

        auditService.record(
                AuditEntityType.HERITAGE_ITEM,
                saved.getId(),
                AuditAction.DELETE,
                null,
                before,
                snapshot(saved)
        );
    }

    private HeritageItem findActive(Long id) {
        return repository.findById(id)
                .filter(h -> !h.isDeleted())
                .orElseThrow(() -> new NoSuchElementException(
                        "Heritage item with id " + id + " was not found"));
    }

    private void apply(HeritageItem item, HeritageItemRequest r) {
        item.setVillageId(r.villageId());
        item.setCategory(r.category());
        item.setName(r.name());
        item.setDescription(r.description());
        item.setSourceId(r.sourceId());
    }

    private ObjectNode snapshot(HeritageItem item) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();

        node.put("villageId", item.getVillageId());
        node.put("category",
                item.getCategory() == null
                        ? null
                        : item.getCategory().name());
        node.put("name", item.getName());
        node.put("description", item.getDescription());
        node.put("sourceId", item.getSourceId());
        node.put("deleted", item.isDeleted());

        return node;
    }
}
