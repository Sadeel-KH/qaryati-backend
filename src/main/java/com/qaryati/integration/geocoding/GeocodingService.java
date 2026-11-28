/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

import com.qaryati.common.error.ExternalServiceException;
import com.qaryati.common.ratelimit.TokenBucket;
import com.qaryati.config.CacheConfig;
import com.qaryati.integration.support.RetryExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

@Service
public class GeocodingService {

    public static final int MAX_LIMIT = 10;
    private static final int MAX_QUERY_LENGTH = 200;

    private static final Logger log = LoggerFactory.getLogger(GeocodingService.class);

    private final GeocodingProvider provider;
    private final RetryExecutor retryExecutor;
    private final TokenBucket rateLimiter;

    public GeocodingService(GeocodingProvider provider, RetryExecutor geocodingRetryExecutor,
                            TokenBucket geocodingRateLimiter) {
        this.provider = provider;
        this.retryExecutor = geocodingRetryExecutor;
        this.rateLimiter = geocodingRateLimiter;
    }

    // Empty results and failures are NOT cached: a temporary problem must not stick for 24h.
    @Cacheable(cacheNames = CacheConfig.GEOCODING,
            key = "'search:' + #query.trim().toLowerCase() + ':' + #limit",
            unless = "#result.isEmpty()")
    public List<GeoLocation> search(String query, int limit) {
        if (query == null || query.isBlank() || query.length() > MAX_QUERY_LENGTH) {
            throw new IllegalArgumentException("Query must be between 1 and " + MAX_QUERY_LENGTH + " characters");
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("Limit must be between 1 and " + MAX_LIMIT);
        }
        String cleaned = query.trim();
        return retryExecutor.execute(() -> callProvider(() -> provider.search(cleaned, limit)));
    }

    // Coordinates are rounded to 4 decimals (~11 m) so nearly identical points share a cache entry.
    @Cacheable(cacheNames = CacheConfig.GEOCODING,
            key = "'reverse:' + T(java.lang.Math).round(#latitude * 10000) + ':' + T(java.lang.Math).round(#longitude * 10000)",
            unless = "#result == null")
    public Optional<GeoLocation> reverse(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Coordinates are out of range");
        }
        return retryExecutor.execute(() -> callProvider(() -> provider.reverse(latitude, longitude)));
    }

    // Every real call to the provider (including retries) must get a token first.
    // A rejected token is retryable: the bucket refills, so waiting a moment is enough.
    private <T> T callProvider(Supplier<T> call) {
        if (!rateLimiter.tryConsume()) {
            throw new ExternalServiceException("Outgoing geocoding rate limit reached", true);
        }
        long start = System.nanoTime();
        try {
            return call.get();
        } finally {
            log.debug("Geocoding call to {} took {} ms", provider.name(), (System.nanoTime() - start) / 1_000_000);
        }
    }
}