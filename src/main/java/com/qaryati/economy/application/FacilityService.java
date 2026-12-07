
package com.qaryati.economy.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.economy.api.FacilityRequest;
import com.qaryati.economy.api.FacilityResponse;
import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.infra.FacilityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class FacilityService {

    private final FacilityRepository repository;
    private final AuditService auditService;

    public FacilityService(
            FacilityRepository repository,
            AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<FacilityResponse> listByVillage(
            Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(FacilityResponse::from);
    }

    @Transactional(readOnly = true)
    public FacilityResponse get(Long id) {
        return FacilityResponse.from(findActive(id));
    }

    @Transactional
    public FacilityResponse create(
            FacilityRequest request, String username) {

        Facility facility = new Facility();
        apply(facility, request);
        facility.setCreatedBy(username);

        Facility saved = repository.save(facility);

        auditService.record(
                AuditEntityType.FACILITY,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                snapshot(saved)
        );

        return FacilityResponse.from(saved);
    }

    @Transactional
    public FacilityResponse update(
            Long id, FacilityRequest request) {

        Facility facility = findActive(id);
        ObjectNode before = snapshot(facility);

        apply(facility, request);

        Facility saved = repository.save(facility);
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
                    AuditEntityType.FACILITY,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges
            );
        }

        return FacilityResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Facility facility = findActive(id);
        ObjectNode before = snapshot(facility);

        facility.setDeleted(true);
        Facility saved = repository.save(facility);

        auditService.record(
                AuditEntityType.FACILITY,
                saved.getId(),
                AuditAction.DELETE,
                null,
                before,
                snapshot(saved)
        );
    }

    private Facility findActive(Long id) {
        return repository.findById(id)
                .filter(f -> !f.isDeleted())
                .orElseThrow(() -> new NoSuchElementException(
                        "Facility with id " + id + " was not found"));
    }

    private void apply(Facility facility, FacilityRequest r) {
        facility.setVillageId(r.villageId());
        facility.setFacilityType(r.facilityType());
        facility.setName(r.name());
        facility.setDescription(r.description());
        facility.setSourceId(r.sourceId());
    }

    private ObjectNode snapshot(Facility facility) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();

        node.put("villageId", facility.getVillageId());
        node.put("facilityType",
                facility.getFacilityType() == null
                        ? null
                        : facility.getFacilityType().name());
        node.put("name", facility.getName());
        node.put("description", facility.getDescription());
        node.put("sourceId", facility.getSourceId());
        node.put("deleted", facility.isDeleted());

        return node;
    }
}
