
package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogEntity;
import com.qaryati.audit.infra.AuditLogRepository;
import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.domain.HeritageCategory;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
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
        HeritageItemService.class,
        AuditService.class,
        AuditActorProvider.class
})
class HeritageItemAuditPersistenceTest {

    @Autowired
    private HeritageItemService service;

    @Autowired
    private HeritageItemRepository items;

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
        service.create(request(villageId, "Original Heritage"), "editor");

        HeritageItem saved = items.findAll().stream()
                .filter(i -> "Original Heritage".equals(i.getName()))
                .findFirst()
                .orElseThrow();

        Long itemId = saved.getId();

        // UPDATE
        service.update(
                itemId,
                request(villageId, "Updated Heritage")
        );

        // DELETE
        service.delete(itemId);

        auditLogs.flush();
        items.flush();
        entityManager.clear();

        List<AuditLogEntity> entries = auditLogs.findAll()
                .stream()
                .filter(e -> e.getEntityType()
                        == AuditEntityType.HERITAGE_ITEM)
                .filter(e -> itemId.equals(e.getEntityId()))
                .toList();

        assertThat(entries).hasSize(3);

        AuditLogEntity created = find(entries, AuditAction.CREATE);
        AuditLogEntity updated = find(entries, AuditAction.UPDATE);
        AuditLogEntity deleted = find(entries, AuditAction.DELETE);

        // CREATE
        assertThat(created.getBeforeValue()).isNull();
        assertThat(created.getAfterValue().get("name").asText())
                .isEqualTo("Original Heritage");
        assertThat(created.getAfterValue().get("category").asText())
                .isEqualTo("FOOD");

        // UPDATE
        assertThat(updated.getBeforeValue().get("name").asText())
                .isEqualTo("Original Heritage");
        assertThat(updated.getAfterValue().get("name").asText())
                .isEqualTo("Updated Heritage");
        assertThat(updated.getBeforeValue().size()).isEqualTo(1);
        assertThat(updated.getAfterValue().size()).isEqualTo(1);

        // DELETE
        assertThat(deleted.getBeforeValue().get("deleted").asBoolean())
                .isFalse();
        assertThat(deleted.getAfterValue().get("deleted").asBoolean())
                .isTrue();

        // METADATA
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.getId()).isNotNull();
            assertThat(entry.getChangedAt()).isNotNull();
            assertThat(entry.getChangedBy()).isNull();
        });

        // SOFT DELETE
        HeritageItem stored = items.findById(itemId)
                .orElseThrow();

        assertThat(stored.isDeleted()).isTrue();
    }

    private HeritageItemRequest request(
            Long villageId, String name) {
        return new HeritageItemRequest(
                villageId,
                HeritageCategory.FOOD,
                name,
                "Heritage description",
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
