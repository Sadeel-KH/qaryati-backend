
package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.economy.api.FacilityRequest;
import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.domain.FacilityType;
import com.qaryati.economy.infra.FacilityRepository;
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
@Import(FacilityService.class)
class FacilityAuditRollbackTest {

    @Autowired
    private FacilityService service;

    @Autowired
    private FacilityRepository facilities;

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

    private Facility createFacility(Long villageId) {
        Facility facility = new Facility();
        facility.setVillageId(villageId);
        facility.setFacilityType(FacilityType.SCHOOL);
        facility.setName("Original Facility");
        facility.setDescription("Original description");

        return facilities.saveAndFlush(facility);
    }

    private FacilityRequest request(Long villageId, String name) {
        return new FacilityRequest(
                villageId,
                FacilityType.SCHOOL,
                name,
                "Updated description",
                null
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackFacilityCreate() {
        Long villageId = createVillage();
        long originalCount = facilities.count();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.FACILITY),
                        anyLong(),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any()
                );

        assertThatThrownBy(() -> service.create(
                request(villageId, "New Facility"),
                "editor"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        assertThat(facilities.count()).isEqualTo(originalCount);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackFacilityUpdate() {
        Long villageId = createVillage();
        Long id = createFacility(villageId).getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.FACILITY),
                        eq(id),
                        eq(AuditAction.UPDATE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(() -> service.update(
                id, request(villageId, "Changed Facility")
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        Facility unchanged = facilities.findById(id).orElseThrow();

        assertThat(unchanged.getName())
                .isEqualTo("Original Facility");
        assertThat(unchanged.getDescription())
                .isEqualTo("Original description");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackFacilityDelete() {
        Long villageId = createVillage();
        Long id = createFacility(villageId).getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.FACILITY),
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

        Facility unchanged = facilities.findById(id).orElseThrow();

        assertThat(unchanged.isDeleted()).isFalse();
    }
}
