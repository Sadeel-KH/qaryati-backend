
package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogEntity;
import com.qaryati.audit.infra.AuditLogRepository;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import({
        FacilityService.class,
        AuditService.class,
        AuditActorProvider.class
})
class FacilityAuditPersistenceTest {

    @Autowired
    private FacilityService service;

    @Autowired
    private FacilityRepository facilities;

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
        service.create(
                request(villageId, "Original Facility"),
                "editor"
        );

        Facility saved = facilities.findAll().stream()
                .filter(f -> "Original Facility".equals(f.getName()))
                .findFirst()
                .orElseThrow();

        Long facilityId = saved.getId();

        // UPDATE
        service.update(
                facilityId,
                request(villageId, "Updated Facility")
        );

        // DELETE
        service.delete(facilityId);

        facilities.flush();
        auditLogs.flush();
        entityManager.clear();

        List<AuditLogEntity> entries = auditLogs.findAll()
                .stream()
                .filter(e -> e.getEntityType() == AuditEntityType.FACILITY)
                .filter(e -> facilityId.equals(e.getEntityId()))
                .toList();

        assertThat(entries).hasSize(3);

        AuditLogEntity created = find(entries, AuditAction.CREATE);
        AuditLogEntity updated = find(entries, AuditAction.UPDATE);
        AuditLogEntity deleted = find(entries, AuditAction.DELETE);

        // CREATE
        assertThat(created.getBeforeValue()).isNull();
        assertThat(created.getAfterValue().get("name").asText())
                .isEqualTo("Original Facility");
        assertThat(created.getAfterValue().get("facilityType").asText())
                .isEqualTo("SCHOOL");

        // UPDATE
        assertThat(updated.getBeforeValue().get("name").asText())
                .isEqualTo("Original Facility");
        assertThat(updated.getAfterValue().get("name").asText())
                .isEqualTo("Updated Facility");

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
        Facility stored = facilities.findById(facilityId)
                .orElseThrow();

        assertThat(stored.isDeleted()).isTrue();
    }

    private FacilityRequest request(Long villageId, String name) {
        return new FacilityRequest(
                villageId,
                FacilityType.SCHOOL,
                name,
                "Facility description",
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
