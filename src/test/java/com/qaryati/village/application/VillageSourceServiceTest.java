
package com.qaryati.village.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceRepository;
import com.qaryati.village.api.SourceLinkResponse;
import com.qaryati.village.api.VillageNameSourceRequest;
import com.qaryati.village.api.VillageSourceRequest;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.domain.VillageNameType;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(VillageSourceService.class)
class VillageSourceServiceTest {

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

    private Long villageId;
    private Long sourceId;
    private Long nameId;

    @BeforeEach
    void setUp() {

        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);

        village = villages.saveAndFlush(village);
        villageId = village.getId();

        SourceEntity source = new SourceEntity();
        source.setTitle("Village Historical Record");
        source.setOrganization("Historical Archive");
        source.setUrl("https://example.com/source");

        source = sources.saveAndFlush(source);
        sourceId = source.getId();

        VillageName name = new VillageName();
        name.setVillage(village);
        name.setName("Burqin");
        name.setNameType(VillageNameType.FORMER);
        name.setLanguage("en");

        name = villageNames.saveAndFlush(name);
        nameId = name.getId();
    }

    @Test
    void getVillageSourcesReturnsEmptyListInitially() {

        List<SourceLinkResponse> result =
                service.getVillageSources(villageId);

        assertThat(result).isEmpty();
    }

    @Test
    void addVillageSourceCreatesLink() {

        VillageSourceRequest request =
                new VillageSourceRequest(sourceId, "OVERVIEW");

        SourceLinkResponse result =
                service.addVillageSource(villageId, request);

        assertThat(result.sourceId()).isEqualTo(sourceId);
        assertThat(result.informationType()).isEqualTo("OVERVIEW");
        assertThat(result.title()).isEqualTo("Village Historical Record");
        assertThat(result.linkedAt()).isNotNull();

        verify(auditService).record(
                eq(AuditEntityType.VILLAGE),
                eq(villageId),
                eq(AuditAction.CREATE),
                isNull(),
                isNull(),
                any()
        );
    }

    @Test
    void addDuplicateVillageSourceThrowsConflict() {

        VillageSourceRequest request =
                new VillageSourceRequest(sourceId, "OVERVIEW");

        service.addVillageSource(villageId, request);

        assertThatThrownBy(() ->
                service.addVillageSource(villageId, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Source link already exists");
    }

    @Test
    void removeVillageSourceDeletesLink() {

        VillageSourceRequest request =
                new VillageSourceRequest(sourceId, "OVERVIEW");

        service.addVillageSource(villageId, request);

        service.removeVillageSource(
                villageId, sourceId, "OVERVIEW"
        );

        assertThat(service.getVillageSources(villageId))
                .isEmpty();

        verify(auditService).record(
                eq(AuditEntityType.VILLAGE),
                eq(villageId),
                eq(AuditAction.DELETE),
                isNull(),
                any(),
                isNull()
        );
    }

    @Test
    void removeMissingVillageSourceThrowsNotFound() {

        assertThatThrownBy(() ->
                service.removeVillageSource(
                        villageId, 999999L, "OVERVIEW"
                ))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Source link not found");
    }

    @Test
    void getNameSourcesReturnsEmptyListInitially() {

        List<SourceLinkResponse> result =
                service.getNameSources(villageId, nameId);

        assertThat(result).isEmpty();
    }

    @Test
    void addNameSourceCreatesLink() {

        VillageNameSourceRequest request =
                new VillageNameSourceRequest(sourceId);

        SourceLinkResponse result =
                service.addNameSource(villageId, nameId, request);

        assertThat(result.sourceId()).isEqualTo(sourceId);
        assertThat(result.title()).isEqualTo("Village Historical Record");
        assertThat(result.linkedAt()).isNotNull();

        verify(auditService).record(
                eq(AuditEntityType.VILLAGE),
                eq(villageId),
                eq(AuditAction.CREATE),
                isNull(),
                isNull(),
                any()
        );
    }

    @Test
    void addDuplicateNameSourceThrowsConflict() {

        VillageNameSourceRequest request =
                new VillageNameSourceRequest(sourceId);

        service.addNameSource(villageId, nameId, request);

        assertThatThrownBy(() ->
                service.addNameSource(villageId, nameId, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Source link already exists");
    }

    @Test
    void removeNameSourceDeletesLink() {

        service.addNameSource(
                villageId,
                nameId,
                new VillageNameSourceRequest(sourceId)
        );

        service.removeNameSource(villageId, nameId, sourceId);

        assertThat(service.getNameSources(villageId, nameId))
                .isEmpty();

        verify(auditService).record(
                eq(AuditEntityType.VILLAGE),
                eq(villageId),
                eq(AuditAction.DELETE),
                isNull(),
                any(),
                isNull()
        );
    }

    @Test
    void getSourcesForNonExistingVillageThrowsNotFound() {

        assertThatThrownBy(() ->
                service.getVillageSources(999999L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Village not found");
    }

    @Test
    void addSourceToNonExistingNameThrowsNotFound() {

        assertThatThrownBy(() ->
                service.addNameSource(
                        villageId,
                        999999L,
                        new VillageNameSourceRequest(sourceId)
                ))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Village name not found");
    }

    @Test
    void addNonExistingSourceThrowsUnprocessableEntity() {

        assertThatThrownBy(() ->
                service.addVillageSource(
                        villageId,
                        new VillageSourceRequest(999999L, "OVERVIEW")
                ))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Source not found");
    }
    @Test
void getSourcesForNonExistingNameThrowsNotFound() {

    assertThatThrownBy(() ->
            service.getNameSources(villageId, 999999L))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Village name not found");
}

@Test
void removeMissingNameSourceThrowsNotFound() {

    assertThatThrownBy(() ->
            service.removeNameSource(villageId, nameId, 999999L))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Source link not found");
}

@Test
void removeVillageSourceForNonExistingVillageThrowsNotFound() {

    assertThatThrownBy(() ->
            service.removeVillageSource(999999L, sourceId, "OVERVIEW"))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Village not found");
}
}
