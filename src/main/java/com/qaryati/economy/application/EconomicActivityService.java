package com.qaryati.economy.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.economy.api.EconomicActivityRequest;
import com.qaryati.economy.api.EconomicActivityResponse;
import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.infra.EconomicActivityRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EconomicActivityService {

    private final EconomicActivityRepository repository;
    private final AuditService auditService;

    public EconomicActivityService(EconomicActivityRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<EconomicActivityResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(EconomicActivityResponse::from);
    }

    @Transactional(readOnly = true)
    public EconomicActivityResponse get(Long id) {
        return EconomicActivityResponse.from(findActive(id));
    }

    @Transactional
    public EconomicActivityResponse create(EconomicActivityRequest request, String username) {
        EconomicActivity activity = new EconomicActivity();
        apply(activity, request);
        activity.setCreatedBy(username);
        EconomicActivity saved = repository.save(activity);
        auditService.record(AuditEntityType.ECONOMIC_ACTIVITY, saved.getId(),
                AuditAction.CREATE, null, null, snapshot(saved));
        return EconomicActivityResponse.from(saved);
    }

    @Transactional
    public EconomicActivityResponse update(Long id, EconomicActivityRequest request) {
        EconomicActivity activity = findActive(id);
        // optional check: a client that sends its version is protected from overwriting newer edits
        if (request.version() != null && !request.version().equals(activity.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Economic activity " + id + " was modified by someone else");
        }
        ObjectNode before = snapshot(activity);
        apply(activity, request);
        EconomicActivity saved = repository.save(activity);
        repository.flush(); // so the response carries the new version
        auditService.record(AuditEntityType.ECONOMIC_ACTIVITY, saved.getId(),
                AuditAction.UPDATE, null, before, snapshot(saved));
        return EconomicActivityResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        EconomicActivity activity = findActive(id);
        ObjectNode before = snapshot(activity);
        activity.setDeleted(true);
        repository.save(activity);
        auditService.record(AuditEntityType.ECONOMIC_ACTIVITY, id,
                AuditAction.DELETE, null, before, null);
    }

    private EconomicActivity findActive(Long id) {
        return repository.findById(id)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Economic activity", id));
    }

    private void apply(EconomicActivity activity, EconomicActivityRequest r) {
        activity.setVillageId(r.villageId());
        activity.setCategory(r.category());
        activity.setName(r.name());
        activity.setDescription(r.description());
        activity.setSourceId(r.sourceId());
    }

    private ObjectNode snapshot(EconomicActivity a) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("village_id", a.getVillageId());
        node.put("category", a.getCategory() == null ? null : a.getCategory().toString());
        node.put("name", a.getName());
        node.put("description", a.getDescription());
        if (a.getSourceId() == null) {
            node.putNull("source_id");
        } else {
            node.put("source_id", a.getSourceId());
        }
        return node;
    }
}