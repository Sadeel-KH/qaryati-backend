
package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;

@DataJpaTest
@ActiveProfiles("test")
@Import(HeritageItemService.class)
class HeritageItemAuditRollbackTest {

    @Autowired
    private HeritageItemService service;

    @Autowired
    private HeritageItemRepository items;

    @Autowired
    private VillageRepository villages;

    @Autowired
    private GovernorateRepository governorates;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private AuditService auditService;

    private Long createVillage() {
        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);

        return villages.saveAndFlush(village).getId();
    }

    private HeritageItem createItem(Long villageId) {
        HeritageItem item = new HeritageItem();
        item.setVillageId(villageId);
        item.setCategory(HeritageCategory.FOOD);
        item.setName("Original Heritage");
        item.setDescription("Original description");

        return items.saveAndFlush(item);
    }

    private HeritageItemRequest request(
            Long villageId, String name) {
        return new HeritageItemRequest(
                villageId,
                HeritageCategory.FOOD,
                name,
                "Updated description",
                null
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackHeritageCreate() {
        Long villageId = createVillage();
        long originalCount = items.count();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.HERITAGE_ITEM),
                        anyLong(),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any()
                );

        assertThatThrownBy(() -> service.create(
                request(villageId, "New Heritage"),
                "editor"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        assertThat(items.count()).isEqualTo(originalCount);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackHeritageUpdate() {
        Long villageId = createVillage();
        Long id = createItem(villageId).getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.HERITAGE_ITEM),
                        eq(id),
                        eq(AuditAction.UPDATE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(() -> service.update(
                id, request(villageId, "Changed Heritage")
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        HeritageItem unchanged = items.findById(id)
                .orElseThrow();

        assertThat(unchanged.getName())
                .isEqualTo("Original Heritage");
        assertThat(unchanged.getDescription())
                .isEqualTo("Original description");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackHeritageDelete() {
        Long villageId = createVillage();
        Long id = createItem(villageId).getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.HERITAGE_ITEM),
                        eq(id),
                        eq(AuditAction.DELETE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        HeritageItem unchanged = items.findById(id)
                .orElseThrow();

        assertThat(unchanged.isDeleted()).isFalse();
    }
}
