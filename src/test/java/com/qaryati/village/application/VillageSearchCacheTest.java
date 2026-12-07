
package com.qaryati.village.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.config.CacheConfig;
import com.qaryati.village.api.VillageCreateRequest;
import com.qaryati.village.api.VillageUpdateRequest;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.LocalAuthorityRepository;
import com.qaryati.village.infra.VillageRepository;
import org.springframework.cache.CacheManager;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRelationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
    CacheConfig.class,
    VillageService.class,
    VillageDetailsService.class
})
class VillageSearchCacheTest {

    @MockitoBean
    VillageRepository villages;

    @MockitoBean
    GovernorateRepository governorates;
    @MockitoBean
VillageNameRepository names;

@MockitoBean
VillageRelationRepository relations;

@Autowired
VillageDetailsService detailsService;

    @MockitoBean
    LocalAuthorityRepository authorities;

    @MockitoBean
    AuditService auditService;

    @Autowired
    VillageService service;
    @Autowired
    CacheManager cacheManager;

    private Governorate governorate;

   @BeforeEach
void setUp() {
    cacheManager.getCache(CacheConfig.VILLAGE_SEARCH).clear();

    governorate = new Governorate();
    governorate.setId(1L);
    governorate.setNameAr("Jenin");
}

    private Village existingVillage() {
        Village village = new Village();
        village.setId(5L);
        village.setNameAr("Burqin");
        village.setGovernorate(governorate);
        village.setVersion(0L);
        return village;
    }

    private void search() {
        service.search("x", null, 0, 20, "nameAr", "asc");
    }

    private void stubSearch() {
        when(villages.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
    }

    @Test
    void search_sameParams_hitsRepositoryOnce() {
        stubSearch();

        search();
        search();

        verify(villages, times(1))
                .findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void create_evictsSearchCache() {
        stubSearch();

        when(governorates.findById(1L))
                .thenReturn(Optional.of(governorate));

        when(villages.save(any(Village.class))).thenAnswer(invocation -> {
            Village village = invocation.getArgument(0);
            village.setId(10L);
            village.setVersion(0L);
            return village;
        });

        search();

        service.create(new VillageCreateRequest(
                "Burqin", "Burqin", null, null,
                1L, null, null, null, null, null, null, null
        ));

        search();

        verify(villages, times(2))
                .findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void update_evictsSearchCache() {
        stubSearch();

        Village village = existingVillage();

        when(villages.findByIdAndDeletedFalse(5L))
                .thenReturn(Optional.of(village));

        when(governorates.findById(1L))
                .thenReturn(Optional.of(governorate));

        when(villages.saveAndFlush(village)).thenReturn(village);

        search();

        service.update(5L, new VillageUpdateRequest(
                "Burqin", "Updated Burqin", null, null,
                1L, null, null, null, null, null, null, null, 0L
        ));

        search();

        verify(villages, times(2))
                .findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void delete_evictsSearchCache() {
        stubSearch();

        when(villages.findByIdAndDeletedFalse(5L))
                .thenReturn(Optional.of(existingVillage()));

        search();

        service.delete(5L);

        search();

        verify(villages, times(2))
                .findAll(any(Specification.class), any(Pageable.class));
    }
    @Test
void search_differentQueriesWithSameHash_doNotShareCache() {
    stubSearch();

    service.search("Aa", null, 0, 20, "nameAr", "asc");
    service.search("BB", null, 0, 20, "nameAr", "asc");

    verify(villages, times(2))
            .findAll(any(Specification.class), any(Pageable.class));
}
@Test
void deleteName_evictsSearchCache() {
    stubSearch();

    VillageName name = new VillageName();
    name.setId(7L);
    name.setVillage(existingVillage());

    when(names.findById(7L))
            .thenReturn(Optional.of(name));

    search();

    detailsService.deleteName(5L, 7L);

    search();

    verify(names).delete(name);

    verify(villages, times(2))
            .findAll(any(Specification.class), any(Pageable.class));
}
}
