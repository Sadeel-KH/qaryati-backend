
package com.qaryati.village.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.village.api.VillageUpdateRequest;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;

@DataJpaTest
@ActiveProfiles("test")
@Import(VillageService.class)
class VillageAuditRollbackTest {

    @Autowired
    private VillageService villageService;

    @Autowired
    private VillageRepository villages;

    @Autowired
    private GovernorateRepository governorates;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private AuditService auditService;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackVillageUpdate() {

        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);

        Village saved = villages.saveAndFlush(village);

        Long villageId = saved.getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.VILLAGE),
                        eq(villageId),
                        eq(AuditAction.UPDATE),
                        isNull(),
                        any(JsonNode.class),
                        any(JsonNode.class)
                );

        VillageUpdateRequest request = new VillageUpdateRequest(
                "برقين",
                "Burqin Village",
                null,
                null,
                governorate.getId(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                saved.getVersion()
        );

        assertThatThrownBy(() -> villageService.update(villageId, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        Village unchanged = villages.findById(villageId).orElseThrow();

        assertThat(unchanged.getNameEn()).isEqualTo("Burqin");
        assertThat(unchanged.getVersion()).isEqualTo(saved.getVersion());
    }
}
