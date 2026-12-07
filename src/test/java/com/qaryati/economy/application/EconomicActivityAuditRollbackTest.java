
package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;

@DataJpaTest
@ActiveProfiles("test")
@Import(EconomicActivityService.class)
class EconomicActivityAuditRollbackTest {

    @Autowired
    private EconomicActivityService service;

    @Autowired
    private EconomicActivityRepository activities;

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

    private EconomicActivity createActivity(Long villageId) {
        EconomicActivity activity = new EconomicActivity();
        activity.setVillageId(villageId);
        activity.setCategory(EconomicCategory.CROP);
        activity.setName("Original Activity");
        activity.setDescription("Original description");

        return activities.saveAndFlush(activity);
    }

    private EconomicActivityRequest request(
            Long villageId, String name) {
        return new EconomicActivityRequest(
                villageId,
                EconomicCategory.CROP,
                name,
                "Updated description",
                null
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackEconomicCreate() {
        Long villageId = createVillage();
        long originalCount = activities.count();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.ECONOMIC_ACTIVITY),
                        anyLong(),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any()
                );

        assertThatThrownBy(() -> service.create(
                request(villageId, "New Activity"),
                "editor"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        assertThat(activities.count()).isEqualTo(originalCount);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackEconomicUpdate() {
        Long villageId = createVillage();
        Long id = createActivity(villageId).getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.ECONOMIC_ACTIVITY),
                        eq(id),
                        eq(AuditAction.UPDATE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(() -> service.update(
                id,
                request(villageId, "Changed Activity")
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        EconomicActivity unchanged =
                activities.findById(id).orElseThrow();

        assertThat(unchanged.getName())
                .isEqualTo("Original Activity");
        assertThat(unchanged.getDescription())
                .isEqualTo("Original description");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackEconomicDelete() {
        Long villageId = createVillage();
        Long id = createActivity(villageId).getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.ECONOMIC_ACTIVITY),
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

        EconomicActivity unchanged =
                activities.findById(id).orElseThrow();

        assertThat(unchanged.isDeleted()).isFalse();
    }
}
