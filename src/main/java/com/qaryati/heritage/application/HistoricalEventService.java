
package com.qaryati.heritage.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.api.HistoricalEventResponse;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class HistoricalEventService {

    private final HistoricalEventRepository repository;
    private final AuditService auditService;

    public HistoricalEventService(
            HistoricalEventRepository repository,
            AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<HistoricalEventResponse> listByVillage(
            Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HistoricalEventResponse::from);
    }

    @Transactional(readOnly = true)
    public HistoricalEventResponse get(Long id) {
        return HistoricalEventResponse.from(findActive(id));
    }

    @Transactional
    public HistoricalEventResponse create(
            HistoricalEventRequest request, String username) {

        HistoricalEvent event = new HistoricalEvent();
        apply(event, request);
        event.setCreatedBy(username);

        HistoricalEvent saved = repository.save(event);

        auditService.record(
                AuditEntityType.HISTORICAL_EVENT,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                snapshot(saved)
        );

        return HistoricalEventResponse.from(saved);
    }

    @Transactional
    public HistoricalEventResponse update(
            Long id, HistoricalEventRequest request) {

        HistoricalEvent event = findActive(id);
        ObjectNode before = snapshot(event);

        apply(event, request);

        HistoricalEvent saved = repository.save(event);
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
                    AuditEntityType.HISTORICAL_EVENT,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges
            );
        }

        return HistoricalEventResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        HistoricalEvent event = findActive(id);
        ObjectNode before = snapshot(event);

        event.setDeleted(true);
        HistoricalEvent saved = repository.save(event);

        auditService.record(
                AuditEntityType.HISTORICAL_EVENT,
                saved.getId(),
                AuditAction.DELETE,
                null,
                before,
                snapshot(saved)
        );
    }

    private HistoricalEvent findActive(Long id) {
        return repository.findById(id)
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> new NoSuchElementException(
                        "Historical event with id " + id + " was not found"));
    }

    private void apply(
            HistoricalEvent event, HistoricalEventRequest r) {
        event.setVillageId(r.villageId());
        event.setTitle(r.title());
        event.setDescription(r.description());
        event.setEventYear(r.eventYear());
        event.setSourceId(r.sourceId());
    }

    private ObjectNode snapshot(HistoricalEvent event) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();

        node.put("villageId", event.getVillageId());
        node.put("title", event.getTitle());
        node.put("description", event.getDescription());
        node.put("eventYear", event.getEventYear());
        node.put("sourceId", event.getSourceId());
        node.put("deleted", event.isDeleted());

        return node;
    }
}
