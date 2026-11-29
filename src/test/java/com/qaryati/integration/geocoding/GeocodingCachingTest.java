/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

import com.qaryati.common.error.ExternalServiceException;
import com.qaryati.config.CacheConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "qaryati.geocoding.max-requests-per-second=1000",
        "qaryati.geocoding.initial-backoff-ms=1"})
class GeocodingCachingTest {

    private static final GeoLocation BURQIN = new GeoLocation("Burqin, Jenin", 32.46, 35.27, "test");

    @MockitoBean
    private GeocodingProvider provider;

    @Autowired
    private GeocodingService service;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCache() {
        cacheManager.getCache(CacheConfig.GEOCODING).clear();
    }

    @Test
    void sameQueryIsServedFromCacheAfterFirstCall() {
        when(provider.search(anyString(), anyInt())).thenReturn(List.of(BURQIN));

        service.search("Burqin", 5);
        service.search("  burqin ", 5);   // normalized to the same key

        verify(provider, times(1)).search(anyString(), anyInt());
    }

    @Test
    void failuresAreNotCached() {
        when(provider.search(anyString(), anyInt()))
                .thenThrow(new ExternalServiceException("down", false))
                .thenReturn(List.of(BURQIN));

        assertThatThrownBy(() -> service.search("Burqin", 5)).isInstanceOf(ExternalServiceException.class);

        assertThat(service.search("Burqin", 5)).containsExactly(BURQIN);
    }

    @Test
    void emptyResultsAreNotCached() {
        when(provider.search(anyString(), anyInt())).thenReturn(List.of());

        service.search("Nowhere", 5);
        service.search("Nowhere", 5);

        verify(provider, times(2)).search(anyString(), anyInt());
    }
}