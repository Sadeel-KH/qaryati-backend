package com.qaryati.integration.geocoding;

import java.util.List;
import java.util.Optional;

/**
 * Port for any geocoding provider. Implementations must throw
 * {@link com.qaryati.common.error.ExternalServiceException} for provider failures
 * and say whether the failure is retryable.
 */
public interface GeocodingProvider {

    List<GeoLocation> search(String query, int limit);

    Optional<GeoLocation> reverse(double latitude, double longitude);

    String name();
}