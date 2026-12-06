package com.qaryati.village.application;
import com.qaryati.village.api.NearbyVillageResponse;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.village.api.VillageCreateRequest;
import com.qaryati.village.api.VillagePageResponse;
import com.qaryati.village.api.VillageResponse;
import com.qaryati.village.api.VillageUpdateRequest;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.LocalAuthorityRepository;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import com.qaryati.audit.application.AuditService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VillageServiceTest {

    @Mock VillageRepository villages;
    @Mock GovernorateRepository governorates;
    @Mock LocalAuthorityRepository authorities;
    @Mock AuditService auditService;

    VillageService service;
    Governorate jenin;

    @BeforeEach
    void setUp() {
       service = new VillageService(villages, governorates, authorities, auditService);
        jenin = new Governorate();
        jenin.setId(1L);
        jenin.setNameAr("جنين");
    }

    private VillageCreateRequest createReq(BigDecimal lat, BigDecimal lon, Long govId) {
        return new VillageCreateRequest("برقين", "Burqin", null, null, govId, null,
                lat, lon, null, null, null, null);
    }

    private Village existing(long version) {
        Village v = new Village();
        v.setId(2L);
        v.setNameAr("برقين");
        v.setGovernorate(jenin);
        v.setVersion(version);
        return v;
    }

    // ---------- create ----------

    @Test
    void create_savesVillageAndReturnsResponse() {
        when(governorates.findById(1L)).thenReturn(Optional.of(jenin));
        when(villages.save(any(Village.class))).thenAnswer(i -> {
            Village v = i.getArgument(0);
            v.setId(10L);
            v.setVersion(0L);
            return v;
        });

        VillageResponse r = service.create(createReq(new BigDecimal("32.46"), new BigDecimal("35.27"), 1L));

        assertThat(r.id()).isEqualTo(10L);
        assertThat(r.governorateNameAr()).isEqualTo("جنين");
    }
    @Test
void create_recordsAuditLog() {
    when(governorates.findById(1L)).thenReturn(Optional.of(jenin));
    when(villages.save(any(Village.class))).thenAnswer(invocation -> {
        Village v = invocation.getArgument(0);
        v.setId(10L);
        v.setVersion(0L);
        return v;
    });

    service.create(createReq(null, null, 1L));

    org.mockito.ArgumentCaptor<com.fasterxml.jackson.databind.JsonNode> after =
            org.mockito.ArgumentCaptor.forClass(com.fasterxml.jackson.databind.JsonNode.class);

    verify(auditService).record(
            org.mockito.ArgumentMatchers.eq(com.qaryati.audit.domain.AuditEntityType.VILLAGE),
            org.mockito.ArgumentMatchers.eq(10L),
            org.mockito.ArgumentMatchers.eq(com.qaryati.audit.domain.AuditAction.CREATE),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            after.capture()
    );

    assertThat(after.getValue().get("name_en").asText()).isEqualTo("Burqin");
    assertThat(after.getValue().get("governorate_id").asLong()).isEqualTo(1L);
}

    @Test
    void create_unknownGovernorate_throwsNotFound() {
        when(governorates.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(createReq(null, null, 99L)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(villages, never()).save(any());
    }

    @Test
    void create_onlyOneCoordinate_throwsIllegalArgument() {
        when(governorates.findById(1L)).thenReturn(Optional.of(jenin));

        assertThatThrownBy(() -> service.create(createReq(new BigDecimal("32.46"), null, 1L)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(villages, never()).save(any());
    }

    // ---------- get ----------

    @Test
    void get_existing_returnsResponse() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(existing(0)));

        assertThat(service.get(2L).nameAr()).isEqualTo("برقين");
    }

    @Test
    void get_missing_throwsNotFound() {
        when(villages.findByIdAndDeletedFalse(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(999L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- update ----------

    @Test
    void update_matchingVersion_updatesFields() {
        Village v = existing(0);
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(v));
        when(governorates.findById(1L)).thenReturn(Optional.of(jenin));
        when(villages.saveAndFlush(v)).thenReturn(v);

        VillageUpdateRequest req = new VillageUpdateRequest("برقين", "Burqin Village", null, null,
                1L, null, null, null, null, null, null, null, 0L);
        VillageResponse r = service.update(2L, req);

        assertThat(r.nameEn()).isEqualTo("Burqin Village");
    }
    @Test
void update_recordsOnlyChangedFieldsInAudit() {
    Village v = existing(0);
    v.setNameEn("Burqin");

    when(villages.findByIdAndDeletedFalse(2L))
            .thenReturn(Optional.of(v));
    when(governorates.findById(1L))
            .thenReturn(Optional.of(jenin));
    when(villages.saveAndFlush(v)).thenReturn(v);

    VillageUpdateRequest req = new VillageUpdateRequest(
            v.getNameAr(), "Burqin Village", null, null,
            1L, null, null, null, null, null, null, null, 0L
    );

    service.update(2L, req);

    org.mockito.ArgumentCaptor<com.fasterxml.jackson.databind.JsonNode> before =
            org.mockito.ArgumentCaptor.forClass(com.fasterxml.jackson.databind.JsonNode.class);
    org.mockito.ArgumentCaptor<com.fasterxml.jackson.databind.JsonNode> after =
            org.mockito.ArgumentCaptor.forClass(com.fasterxml.jackson.databind.JsonNode.class);

    verify(auditService).record(
            org.mockito.ArgumentMatchers.eq(com.qaryati.audit.domain.AuditEntityType.VILLAGE),
            org.mockito.ArgumentMatchers.eq(2L),
            org.mockito.ArgumentMatchers.eq(com.qaryati.audit.domain.AuditAction.UPDATE),
            org.mockito.ArgumentMatchers.isNull(),
            before.capture(),
            after.capture()
    );

    assertThat(before.getValue().size()).isEqualTo(1);
    assertThat(after.getValue().size()).isEqualTo(1);
    assertThat(before.getValue().get("name_en").asText()).isEqualTo("Burqin");
    assertThat(after.getValue().get("name_en").asText()).isEqualTo("Burqin Village");
}

    @Test
    void update_staleVersion_throwsOptimisticLockingFailure() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(existing(1)));

        VillageUpdateRequest req = new VillageUpdateRequest("برقين", null, null, null,
                1L, null, null, null, null, null, null, null, 0L);

        assertThatThrownBy(() -> service.update(2L, req))
                .isInstanceOf(OptimisticLockingFailureException.class);
        verify(villages, never()).saveAndFlush(any());
    }

    // ---------- delete ----------

    @Test
    void delete_marksVillageAsDeleted() {
        Village v = existing(0);
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(v));

        service.delete(2L);

        assertThat(v.isDeleted()).isTrue();
        verify(villages, never()).delete(any(Village.class));
    }
    @Test
void delete_recordsAuditLog() {
    Village v = existing(0);

    when(villages.findByIdAndDeletedFalse(2L))
            .thenReturn(Optional.of(v));

    service.delete(2L);

    org.mockito.ArgumentCaptor<com.fasterxml.jackson.databind.JsonNode> before =
            org.mockito.ArgumentCaptor.forClass(com.fasterxml.jackson.databind.JsonNode.class);
    org.mockito.ArgumentCaptor<com.fasterxml.jackson.databind.JsonNode> after =
            org.mockito.ArgumentCaptor.forClass(com.fasterxml.jackson.databind.JsonNode.class);

    verify(auditService).record(
            org.mockito.ArgumentMatchers.eq(com.qaryati.audit.domain.AuditEntityType.VILLAGE),
            org.mockito.ArgumentMatchers.eq(2L),
            org.mockito.ArgumentMatchers.eq(com.qaryati.audit.domain.AuditAction.DELETE),
            org.mockito.ArgumentMatchers.isNull(),
            before.capture(),
            after.capture()
    );

    assertThat(before.getValue().get("deleted").asBoolean()).isFalse();
    assertThat(after.getValue().get("deleted").asBoolean()).isTrue();

    verify(villages, never()).delete(any(Village.class));
}
@Test
void nearby_returnsNearbyVillages() {
    Village village = existing(0);
    village.setLatitude(new BigDecimal("32.46"));
    village.setLongitude(new BigDecimal("35.27"));

    VillageRepository.NearbyProjection projection =
            new VillageRepository.NearbyProjection() {
                public Long getId() { return 3L; }
                public String getNameAr() { return "قرية قريبة"; }
                public String getNameEn() { return "Nearby Village"; }
                public BigDecimal getDistanceKm() {
                    return new BigDecimal("5.25");
                }
            };

    when(villages.findByIdAndDeletedFalse(2L))
            .thenReturn(Optional.of(village));

    when(villages.findNearby(2L, 32.46, 35.27, 20.0, 10))
            .thenReturn(List.of(projection));

    List<NearbyVillageResponse> result =
            service.nearby(2L, 20.0, 10);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).id()).isEqualTo(3L);
    assertThat(result.get(0).distanceKm())
            .isEqualByComparingTo("5.25");
}
    // ---------- search ----------

    @Test
    @SuppressWarnings("unchecked")
    void search_validParams_returnsPage() {
        when(villages.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existing(0))));

        VillagePageResponse p = service.search("برق", null, 0, 20, "nameAr", "asc");

        assertThat(p.content()).hasSize(1);
        assertThat(p.totalElements()).isEqualTo(1);
    }

    @Test
    void search_sizeTooLarge_throwsIllegalArgument() {
        assertThatThrownBy(() -> service.search(null, null, 0, 500, "nameAr", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void search_negativePage_throwsIllegalArgument() {
        assertThatThrownBy(() -> service.search(null, null, -1, 20, "nameAr", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void search_disallowedSortField_throwsIllegalArgument() {
        assertThatThrownBy(() -> service.search(null, null, 0, 20, "password", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}