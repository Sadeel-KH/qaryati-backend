
package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogEntity;
import com.qaryati.audit.infra.AuditLogRepository;
import com.qaryati.economy.api.EconomicActivityRequest;
import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.domain.EconomicCategory;
import com.qaryati.economy.infra.EconomicActivityRepository;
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
        EconomicActivityService.class,
        AuditService.class,
        AuditActorProvider.class
})
class EconomicActivityAuditPersistenceTest {

    @Autowired
    private EconomicActivityService service;

    @Autowired
    private EconomicActivityRepository activities;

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

        service.create(
                request(villageId, "Original Activity"),
                "editor"
        );

        EconomicActivity saved = activities.findAll().stream()
                .filter(a -> "Original Activity".equals(a.getName()))
                .findFirst()
                .orElseThrow();

        Long activityId = saved.getId();

        service.update(
                activityId,
                request(villageId, "Updated Activity")
        );

        service.delete(activityId);

        activities.flush();
        auditLogs.flush();
        entityManager.clear();

        List<AuditLogEntity> entries = auditLogs.findAll()
                .stream()
                .filter(e -> e.getEntityType()
                        == AuditEntityType.ECONOMIC_ACTIVITY)
                .filter(e -> activityId.equals(e.getEntityId()))
                .toList();

        assertThat(entries).hasSize(3);

        AuditLogEntity created = find(entries, AuditAction.CREATE);
        AuditLogEntity updated = find(entries, AuditAction.UPDATE);
        AuditLogEntity deleted = find(entries, AuditAction.DELETE);

        assertThat(created.getBeforeValue()).isNull();
        assertThat(created.getAfterValue().get("name").asText())
                .isEqualTo("Original Activity");
        assertThat(created.getAfterValue().get("category").asText())
                .isEqualTo("CROP");

        assertThat(updated.getBeforeValue().get("name").asText())
                .isEqualTo("Original Activity");
        assertThat(updated.getAfterValue().get("name").asText())
                .isEqualTo("Updated Activity");

        assertThat(updated.getBeforeValue().size()).isEqualTo(1);
        assertThat(updated.getAfterValue().size()).isEqualTo(1);

        assertThat(deleted.getBeforeValue().get("deleted").asBoolean())
                .isFalse();
        assertThat(deleted.getAfterValue().get("deleted").asBoolean())
                .isTrue();

        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.getId()).isNotNull();
            assertThat(entry.getChangedAt()).isNotNull();
            assertThat(entry.getChangedBy()).isNull();
        });

        EconomicActivity stored =
                activities.findById(activityId).orElseThrow();

        assertThat(stored.isDeleted()).isTrue();
    }

    private EconomicActivityRequest request(
            Long villageId, String name) {
        return new EconomicActivityRequest(
                villageId,
                EconomicCategory.CROP,
                name,
                "Economic description",
                null
        );
    }

    private AuditLogEntity find(
            List<AuditLogEntity> entries,
            AuditAction action) {
        return entries.stream()
                .filter(e -> e.getAction() == action)
                .findFirst()
                .orElseThrow();
    }
}
