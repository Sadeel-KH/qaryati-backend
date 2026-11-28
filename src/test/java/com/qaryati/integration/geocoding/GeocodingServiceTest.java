/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

import com.qaryati.common.error.ExternalServiceException;
import com.qaryati.common.ratelimit.TokenBucket;
import com.qaryati.integration.support.RetryExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeocodingServiceTest {

    private static final GeoLocation BURQIN = new GeoLocation("Burqin, Jenin", 32.46, 35.27, "test");

    @Mock
    private GeocodingProvider provider;

    private RetryExecutor retry;
    private GeocodingService service;

    @BeforeEach
    void setUp() {
        retry = new RetryExecutor(3, Duration.ofMillis(1), 2.0, ms -> { /* no real sleeping in tests */ });
        service = new GeocodingService(provider, retry, new TokenBucket(100, 100.0));
    }

    @Test
    void retriesTransientFailureAndThenSucceeds() {
        when(provider.search("Burqin", 5))
                .thenThrow(new ExternalServiceException("timeout", true))
                .thenReturn(List.of(BURQIN));

        assertThat(service.search("Burqin", 5)).containsExactly(BURQIN);
        verify(provider, times(2)).search("Burqin", 5);
    }

    @Test
    void givesUpAfterMaxAttemptsWithoutCrashing() {
        when(provider.search(anyString(), anyInt())).thenThrow(new ExternalServiceException("down", true));

        assertThatThrownBy(() -> service.search("Burqin", 5)).isInstanceOf(ExternalServiceException.class);
        verify(provider, times(3)).search("Burqin", 5);
    }

    @Test
    void doesNotRetryPermanentFailure() {
        when(provider.search(anyString(), anyInt())).thenThrow(new ExternalServiceException("bad", false));

        assertThatThrownBy(() -> service.search("Burqin", 5)).isInstanceOf(ExternalServiceException.class);
        verify(provider, times(1)).search("Burqin", 5);
    }

    @Test
    void failsFastWithoutCallingProviderWhenOutgoingRateLimitIsExhausted() {
        TokenBucket empty = new TokenBucket(1, 0.001);
        empty.tryConsume();
        service = new GeocodingService(provider, retry, empty);

        assertThatThrownBy(() -> service.search("Burqin", 5)).isInstanceOf(ExternalServiceException.class);
        verifyNoInteractions(provider);
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> service.search("  ", 5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search("Burqin", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search("Burqin", 11)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.reverse(95, 10)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(provider);
    }
}