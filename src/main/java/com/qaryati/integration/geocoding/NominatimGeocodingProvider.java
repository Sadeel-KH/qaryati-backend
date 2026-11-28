/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qaryati.common.error.ExternalServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class NominatimGeocodingProvider implements GeocodingProvider {

    private static final String PROVIDER = "nominatim";
    private static final ParameterizedTypeReference<List<NominatimPlace>> PLACE_LIST =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient client;
    private final GeocodingProperties props;

    public NominatimGeocodingProvider(@Qualifier("geocodingRestClient") RestClient client,
                                      GeocodingProperties props) {
        this.client = client;
        this.props = props;
    }

    @Override
    public List<GeoLocation> search(String query, int limit) {
        List<NominatimPlace> places = call(() -> client.get()
                .uri(uri -> uri.path("/search")
                        .queryParam("q", "{q}")          // value is encoded safely (Arabic, &, etc.)
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", limit)
                        .queryParam("countrycodes", props.countryCodes())
                        .queryParam("accept-language", "ar,en")
                        .build(Map.of("q", query)))
                .retrieve()
                .body(PLACE_LIST));

        if (places == null) {
            return List.of();
        }
        return places.stream().map(this::toLocation).filter(Objects::nonNull).toList();
    }

    @Override
    public Optional<GeoLocation> reverse(double latitude, double longitude) {
        NominatimPlace place = call(() -> client.get()
                .uri(uri -> uri.path("/reverse")
                        .queryParam("lat", "{lat}")
                        .queryParam("lon", "{lon}")
                        .queryParam("format", "jsonv2")
                        .queryParam("accept-language", "ar,en")
                        .build(Map.of("lat", latitude, "lon", longitude)))
                .retrieve()
                .body(NominatimPlace.class));

        // Nominatim answers 200 with {"error": "..."} when nothing is found
        if (place == null || place.error() != null) {
            return Optional.empty();
        }
        return Optional.ofNullable(toLocation(place));
    }

    @Override
    public String name() {
        return PROVIDER;
    }

    private GeoLocation toLocation(NominatimPlace place) {
        if (place.lat() == null || place.lon() == null) {
            return null;
        }
        try {
            return new GeoLocation(place.displayName(),
                    Double.parseDouble(place.lat()), Double.parseDouble(place.lon()), PROVIDER);
        } catch (NumberFormatException ex) {
            throw new ExternalServiceException("Provider returned invalid coordinates", ex, false);
        }
    }

    /** Translates every low-level failure into one exception type and decides if a retry makes sense. */
    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException ex) {
            int status = ex.getStatusCode().value();
            boolean retryable = status == 429 || status == 408;   // throttled / timeout: may work later
            throw new ExternalServiceException("Geocoding provider rejected the request (HTTP " + status + ")",
                    ex, retryable);
        } catch (HttpServerErrorException ex) {
            throw new ExternalServiceException("Geocoding provider error (HTTP "
                    + ex.getStatusCode().value() + ")", ex, true);
        } catch (ResourceAccessException ex) {                    // connection problem or timeout
            throw new ExternalServiceException("Geocoding provider unreachable or timed out", ex, true);
        } catch (RestClientException ex) {                        // e.g. response could not be parsed
            throw new ExternalServiceException("Unexpected response from geocoding provider", ex, false);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record NominatimPlace(@JsonProperty("display_name") String displayName,
                          String lat, String lon, String error) {
    }
}