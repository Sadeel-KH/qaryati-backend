
package com.qaryati.economy.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.economy.api.EconomicActivityRequest;
import com.qaryati.economy.api.EconomicActivityResponse;
import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.infra.EconomicActivityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class EconomicActivityService {

    private final EconomicActivityRepository repository;
    private final AuditService auditService;

    public EconomicActivityService(
            EconomicActivityRepository repository,
            AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<EconomicActivityResponse> listByVillage(
            Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(EconomicActivityResponse::from);
    }

    @Transactional(readOnly = true)
    public EconomicActivityResponse get(Long id) {
        return EconomicActivityResponse.from(findActive(id));
    }

    @Transactional
    public EconomicActivityResponse create(
            EconomicActivityRequest request, String username) {

        EconomicActivity activity = new EconomicActivity();
        apply(activity, request);
        activity.setCreatedBy(username);

        EconomicActivity saved = repository.save(activity);

        auditService.record(
                AuditEntityType.ECONOMIC_ACTIVITY,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                snapshot(saved)
        );

        return EconomicActivityResponse.from(saved);
    }

    @Transactional
    public EconomicActivityResponse update(
            Long id, EconomicActivityRequest request) {

        EconomicActivity activity = findActive(id);
        ObjectNode before = snapshot(activity);

        apply(activity, request);

        EconomicActivity saved = repository.save(activity);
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
                beforeChanges.set(
                        field.getKey(), field.getValue());
                afterChanges.set(
                        field.getKey(), newValue);
            }
        }

        if (!afterChanges.isEmpty()) {
            auditService.record(
                    AuditEntityType.ECONOMIC_ACTIVITY,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges
            );
        }

        return EconomicActivityResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        EconomicActivity activity = findActive(id);
        ObjectNode before = snapshot(activity);

        activity.setDeleted(true);
        EconomicActivity saved = repository.save(activity);

        auditService.record(
                AuditEntityType.ECONOMIC_ACTIVITY,
                saved.getId(),
                AuditAction.DELETE,
                null,
                before,
                snapshot(saved)
        );
    }

    private EconomicActivity findActive(Long id) {
        return repository.findById(id)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new NoSuchElementException(
                        "Economic activity with id " + id + " was not found"));
    }

    private void apply(
            EconomicActivity activity, EconomicActivityRequest r) {
        activity.setVillageId(r.villageId());
        activity.setCategory(r.category());
        activity.setName(r.name());
        activity.setDescription(r.description());
        activity.setSourceId(r.sourceId());
    }

    private ObjectNode snapshot(EconomicActivity activity) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();

        node.put("villageId", activity.getVillageId());
        node.put("category",
                activity.getCategory() == null
                        ? null
                        : activity.getCategory().name());
        node.put("name", activity.getName());
        node.put("description", activity.getDescription());
        node.put("sourceId", activity.getSourceId());
        node.put("deleted", activity.isDeleted());

        return node;
    }
}
