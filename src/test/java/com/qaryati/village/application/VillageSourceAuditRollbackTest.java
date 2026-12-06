
package com.qaryati.village.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceRepository;
import com.qaryati.village.api.VillageNameSourceRequest;
import com.qaryati.village.api.VillageSourceRequest;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.domain.VillageNameType;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRepository;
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
@Import(VillageSourceService.class)
class VillageSourceAuditRollbackTest {

    @Autowired
    private VillageSourceService service;

    @Autowired
    private VillageRepository villages;

    @Autowired
    private GovernorateRepository governorates;

    @Autowired
    private SourceRepository sources;

    @Autowired
    private VillageNameRepository villageNames;

    @MockitoBean
    private AuditService auditService;

    private Fixture createFixture() {

        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);
        village = villages.saveAndFlush(village);

        SourceEntity source = new SourceEntity();
        source.setTitle("Historical Village Source");
        source.setOrganization("Historical Archive");
        source.setUrl("https://example.com/source");
        source = sources.saveAndFlush(source);

        VillageName name = new VillageName();
        name.setVillage(village);
        name.setName("Burqin");
        name.setNameType(VillageNameType.FORMER);
        name.setLanguage("en");
        name = villageNames.saveAndFlush(name);

        return new Fixture(
                village.getId(),
                source.getId(),
                name.getId()
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackVillageSourceCreation() {

        Fixture fixture = createFixture();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.VILLAGE),
                        eq(fixture.villageId()),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any(JsonNode.class)
                );

        assertThatThrownBy(() ->
                service.addVillageSource(
                        fixture.villageId(),
                        new VillageSourceRequest(
                                fixture.sourceId(), "OVERVIEW"
                        )
                ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        assertThat(service.getVillageSources(fixture.villageId()))
                .isEmpty();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackVillageSourceDeletion() {

        Fixture fixture = createFixture();

        service.addVillageSource(
                fixture.villageId(),
                new VillageSourceRequest(
                        fixture.sourceId(), "OVERVIEW"
                )
        );

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.VILLAGE),
                        eq(fixture.villageId()),
                        eq(AuditAction.DELETE),
                        isNull(),
                        any(JsonNode.class),
                        isNull()
                );

        assertThatThrownBy(() ->
                service.removeVillageSource(
                        fixture.villageId(),
                        fixture.sourceId(),
                        "OVERVIEW"
                ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        assertThat(service.getVillageSources(fixture.villageId()))
                .hasSize(1);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackVillageNameSourceCreation() {

        Fixture fixture = createFixture();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.VILLAGE),
                        eq(fixture.villageId()),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any(JsonNode.class)
                );

        assertThatThrownBy(() ->
                service.addNameSource(
                        fixture.villageId(),
                        fixture.nameId(),
                        new VillageNameSourceRequest(
                                fixture.sourceId()
                        )
                ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        assertThat(service.getNameSources(
                fixture.villageId(),
                fixture.nameId()
        )).isEmpty();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackVillageNameSourceDeletion() {

        Fixture fixture = createFixture();

        service.addNameSource(
                fixture.villageId(),
                fixture.nameId(),
                new VillageNameSourceRequest(
                        fixture.sourceId()
                )
        );

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.VILLAGE),
                        eq(fixture.villageId()),
                        eq(AuditAction.DELETE),
                        isNull(),
                        any(JsonNode.class),
                        isNull()
                );

        assertThatThrownBy(() ->
                service.removeNameSource(
                        fixture.villageId(),
                        fixture.nameId(),
                        fixture.sourceId()
                ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        assertThat(service.getNameSources(
                fixture.villageId(),
                fixture.nameId()
        )).hasSize(1);
    }

    private record Fixture(
            Long villageId,
            Long sourceId,
            Long nameId
    ) {
    }
}
