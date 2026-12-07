
package com.qaryati.heritage.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.api.LandmarkResponse;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.infra.LandmarkRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class LandmarkService {

    private final LandmarkRepository repository;
    private final AuditService auditService;

    public LandmarkService(
            LandmarkRepository repository,
            AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<LandmarkResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(LandmarkResponse::from);
    }

    @Transactional(readOnly = true)
    public LandmarkResponse get(Long id) {
        return LandmarkResponse.from(findActive(id));
    }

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
                snapshot(saved)
        );

        return LandmarkResponse.from(saved);
    }

    @Transactional
    public LandmarkResponse update(Long id, LandmarkRequest request) {
        Landmark landmark = findActive(id);
        ObjectNode before = snapshot(landmark);

        apply(landmark, request);
        Landmark saved = repository.save(landmark);

        ObjectNode after = snapshot(saved);
        ObjectNode beforeChanges = JsonNodeFactory.instance.objectNode();
        ObjectNode afterChanges = JsonNodeFactory.instance.objectNode();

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
                    AuditEntityType.LANDMARK,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges
            );
        }

        return LandmarkResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Landmark landmark = findActive(id);
        ObjectNode before = snapshot(landmark);

        landmark.setDeleted(true);
        Landmark saved = repository.save(landmark);

        auditService.record(
                AuditEntityType.LANDMARK,
                saved.getId(),
                AuditAction.DELETE,
                null,
                before,
                snapshot(saved)
        );
    }

    private Landmark findActive(Long id) {
        return repository.findById(id)
                .filter(l -> !l.isDeleted())
                .orElseThrow(() -> new NoSuchElementException(
                        "Landmark with id " + id + " was not found"));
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

    private ObjectNode snapshot(Landmark landmark) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();

        node.put("villageId", landmark.getVillageId());
        node.put("nameAr", landmark.getNameAr());
        node.put("nameEn", landmark.getNameEn());
        node.put("landmarkType",
                landmark.getLandmarkType() == null
                        ? null
                        : landmark.getLandmarkType().name());
        node.put("description", landmark.getDescription());

        if (landmark.getLatitude() == null) {
            node.putNull("latitude");
        } else {
            node.put("latitude", landmark.getLatitude());
        }

        if (landmark.getLongitude() == null) {
            node.putNull("longitude");
        } else {
            node.put("longitude", landmark.getLongitude());
        }

        node.put("sourceId", landmark.getSourceId());
        node.put("deleted", landmark.isDeleted());

        return node;
    }
}
