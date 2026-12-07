
package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;

@DataJpaTest
@ActiveProfiles("test")
@Import(LandmarkService.class)
class LandmarkAuditRollbackTest {

    @Autowired
    private LandmarkService service;

    @Autowired
    private LandmarkRepository landmarks;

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

    private Landmark createLandmark(Long villageId) {
        Landmark landmark = new Landmark();
        landmark.setVillageId(villageId);
        landmark.setNameAr("عين الماء");
        landmark.setNameEn("Old Spring");
        landmark.setLandmarkType(LandmarkType.SPRING);

        return landmarks.saveAndFlush(landmark);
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

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackLandmarkCreate() {
        Long villageId = createVillage();
        long originalCount = landmarks.count();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.LANDMARK),
                        anyLong(),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any()
                );

        assertThatThrownBy(
                () -> service.create(request(villageId, "New Spring"), "editor")
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        assertThat(landmarks.count()).isEqualTo(originalCount);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackLandmarkUpdate() {
        Long villageId = createVillage();
        Landmark saved = createLandmark(villageId);
        Long id = saved.getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.LANDMARK),
                        eq(id),
                        eq(AuditAction.UPDATE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(
                () -> service.update(id, request(villageId, "Updated Spring"))
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        Landmark unchanged = landmarks.findById(id).orElseThrow();

        assertThat(unchanged.getNameEn()).isEqualTo("Old Spring");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackLandmarkDelete() {
        Long villageId = createVillage();
        Landmark saved = createLandmark(villageId);
        Long id = saved.getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.LANDMARK),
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

        Landmark unchanged = landmarks.findById(id).orElseThrow();

        assertThat(unchanged.isDeleted()).isFalse();
    }
}
