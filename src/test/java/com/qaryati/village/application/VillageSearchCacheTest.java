package com.qaryati.village.application;

import com.qaryati.config.CacheConfig;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.LocalAuthorityRepository;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {CacheConfig.class, VillageService.class})
class VillageSearchCacheTest {

    @MockitoBean VillageRepository villages;
    @MockitoBean GovernorateRepository governorates;
    @MockitoBean LocalAuthorityRepository authorities;

    @Autowired VillageService service;

    @Test
    @SuppressWarnings("unchecked")
    void search_sameParams_hitsRepositoryOnce() {
        when(villages.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.search("برق", null, 0, 20, "nameAr", "asc");
        service.search("برق", null, 0, 20, "nameAr", "asc");

        verify(villages, times(1)).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void delete_evictsSearchCache() {
        when(villages.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(villages.findByIdAndDeletedFalse(5L)).thenReturn(java.util.Optional.of(new com.qaryati.village.domain.Village()));

        service.search("x", null, 0, 20, "nameAr", "asc");
        service.delete(5L);
        service.search("x", null, 0, 20, "nameAr", "asc");

        verify(villages, times(2)).findAll(any(Specification.class), any(Pageable.class));
    }
}