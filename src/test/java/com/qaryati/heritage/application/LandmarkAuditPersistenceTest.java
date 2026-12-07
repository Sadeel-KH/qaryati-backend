
package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogEntity;
import com.qaryati.audit.infra.AuditLogRepository;
import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;
import com.qaryati.heritage.infra.LandmarkRepository;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.VillageRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import({
        LandmarkService.class,
        AuditService.class,
        AuditActorProvider.class
})
class LandmarkAuditPersistenceTest {

    @Autowired
    private LandmarkService service;

    @Autowired
    private LandmarkRepository landmarks;

    @Autowired
    private AuditLogRepository auditLogs;

    @Autowired
    private VillageRepository villages;

    @Autowired
    private GovernorateRepository governorates;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createUpdateDeletePersistCorrectAuditEntries() {
        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);
        village = villages.saveAndFlush(village);

        Long villageId = village.getId();

        // CREATE
        service.create(request(villageId, "Old Spring"), "editor");

        Landmark saved = landmarks.findAll().stream()
                .filter(l -> "Old Spring".equals(l.getNameEn()))
                .findFirst()
                .orElseThrow();

        Long landmarkId = saved.getId();

        // UPDATE
        service.update(
                landmarkId,
                request(villageId, "Updated Spring")
        );

        // DELETE
        service.delete(landmarkId);

        auditLogs.flush();
        landmarks.flush();
        entityManager.clear();

        List<AuditLogEntity> entries = auditLogs.findAll().stream()
                .filter(e -> e.getEntityType() == AuditEntityType.LANDMARK)
                .filter(e -> landmarkId.equals(e.getEntityId()))
                .toList();

        assertThat(entries).hasSize(3);

        AuditLogEntity created = find(entries, AuditAction.CREATE);
        AuditLogEntity updated = find(entries, AuditAction.UPDATE);
        AuditLogEntity deleted = find(entries, AuditAction.DELETE);

        // CREATE snapshot
        assertThat(created.getBeforeValue()).isNull();
        assertThat(created.getAfterValue().get("nameEn").asText())
                .isEqualTo("Old Spring");

        // UPDATE snapshots
        assertThat(updated.getBeforeValue().get("nameEn").asText())
                .isEqualTo("Old Spring");
        assertThat(updated.getAfterValue().get("nameEn").asText())
                .isEqualTo("Updated Spring");

        assertThat(updated.getBeforeValue().size()).isEqualTo(1);
        assertThat(updated.getAfterValue().size()).isEqualTo(1);

        // DELETE snapshots
        assertThat(deleted.getBeforeValue().get("deleted").asBoolean())
                .isFalse();
        assertThat(deleted.getAfterValue().get("deleted").asBoolean())
                .isTrue();

        // Audit metadata
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.getId()).isNotNull();
            assertThat(entry.getChangedAt()).isNotNull();
            assertThat(entry.getChangedBy()).isNull();
        });

        // Soft delete persisted
        Landmark stored = landmarks.findById(landmarkId).orElseThrow();

        assertThat(stored.isDeleted()).isTrue();
    }

    private LandmarkRequest request(Long villageId, String nameEn) {
        return new LandmarkRequest(
                villageId,
                "عين الماء",
                nameEn,
                LandmarkType.SPRING,
                null,
                null,
                null,
                null
        );
    }

    private AuditLogEntity find(
            List<AuditLogEntity> entries,
            AuditAction action
    ) {
        return entries.stream()
                .filter(e -> e.getAction() == action)
                .findFirst()
                .orElseThrow();
    }
}
