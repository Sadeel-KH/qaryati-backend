package com.qaryati.economy.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.economy.api.FacilityRequest;
import com.qaryati.economy.api.FacilityResponse;
import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.infra.FacilityRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacilityService {

    private final FacilityRepository repository;
    private final AuditService auditService;

    public FacilityService(FacilityRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<FacilityResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(FacilityResponse::from);
    }

    @Transactional(readOnly = true)
    public FacilityResponse get(Long id) {
        return FacilityResponse.from(findActive(id));
    }

    @Transactional
    public FacilityResponse create(FacilityRequest request, String username) {
        Facility facility = new Facility();
        apply(facility, request);
        facility.setCreatedBy(username);
        Facility saved = repository.save(facility);
        auditService.record(AuditEntityType.FACILITY, saved.getId(),
                AuditAction.CREATE, null, null, snapshot(saved));
        return FacilityResponse.from(saved);
    }

    @Transactional
    public FacilityResponse update(Long id, FacilityRequest request) {
        Facility facility = findActive(id);
        // optional check: a client that sends its version is protected from overwriting newer edits
        if (request.version() != null && !request.version().equals(facility.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Facility " + id + " was modified by someone else");
        }
        ObjectNode before = snapshot(facility);
        apply(facility, request);
        Facility saved = repository.save(facility);
        repository.flush(); // so the response carries the new version
        auditService.record(AuditEntityType.FACILITY, saved.getId(),
                AuditAction.UPDATE, null, before, snapshot(saved));
        return FacilityResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Facility facility = findActive(id);
        ObjectNode before = snapshot(facility);
        facility.setDeleted(true);
        repository.save(facility);
        auditService.record(AuditEntityType.FACILITY, id,
                AuditAction.DELETE, null, before, null);
    }

    private Facility findActive(Long id) {
        return repository.findById(id)
                .filter(f -> !f.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Facility", id));
    }

    private void apply(Facility facility, FacilityRequest r) {
        facility.setVillageId(r.villageId());
        facility.setFacilityType(r.facilityType());
        facility.setName(r.name());
        facility.setDescription(r.description());
        facility.setSourceId(r.sourceId());
    }

    private ObjectNode snapshot(Facility f) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("village_id", f.getVillageId());
        node.put("facility_type", f.getFacilityType() == null ? null : f.getFacilityType().toString());
        node.put("name", f.getName());
        node.put("description", f.getDescription());
        if (f.getSourceId() == null) {
            node.putNull("source_id");
        } else {
            node.put("source_id", f.getSourceId());
        }
        return node;
    }
}