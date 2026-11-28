/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

import com.qaryati.common.error.ExternalServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class NominatimGeocodingProviderTest {

    private MockRestServiceServer server;
    private NominatimGeocodingProvider provider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://nominatim.test");
        server = MockRestServiceServer.bindTo(builder).build();
               GeocodingProperties props = new GeocodingProperties(
                "http://nominatim.test", "", "test-agent", "ps", 2000, 3000, 3, 10, 1.0);
        provider = new NominatimGeocodingProvider(builder.build(), props);
    }
    
    
        @Test
    void sendsApiKeyOnlyWhenConfigured() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://provider.test");
        MockRestServiceServer keyed = MockRestServiceServer.bindTo(builder).build();
        NominatimGeocodingProvider withKey = new NominatimGeocodingProvider(builder.build(),
                new GeocodingProperties("http://provider.test", "secret-key", "agent", "ps", 2000, 3000, 3, 10, 1.0));

        keyed.expect(method(HttpMethod.GET))
                .andExpect(queryParam("key", "secret-key"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(withKey.search("Burqin", 5)).isEmpty();
        keyed.verify();
    }

    @Test
    void parsesSearchResults() {
        server.expect(method(HttpMethod.GET))
                .andExpect(queryParam("q", "Burqin"))
                .andExpect(queryParam("countrycodes", "ps"))
                .andRespond(withSuccess(
                        "[{\"display_name\":\"Burqin, Jenin\",\"lat\":\"32.46\",\"lon\":\"35.27\",\"extra\":\"ignored\"}]",
                        MediaType.APPLICATION_JSON));

        List<GeoLocation> result = provider.search("Burqin", 5);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).displayName()).isEqualTo("Burqin, Jenin");
        assertThat(result.get(0).latitude()).isEqualTo(32.46);
        assertThat(result.get(0).provider()).isEqualTo("nominatim");
        server.verify();
    }

    @Test
    void reverseReturnsEmptyWhenProviderFindsNothing() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"error\":\"Unable to geocode\"}", MediaType.APPLICATION_JSON));

        Optional<GeoLocation> result = provider.reverse(10.0, 10.0);

        assertThat(result).isEmpty();
    }

    @Test
    void serverErrorIsReportedAsRetryable() {
        server.expect(method(HttpMethod.GET)).andRespond(withServerError());

        assertThatThrownBy(() -> provider.search("Burqin", 5))
                .isInstanceOfSatisfying(ExternalServiceException.class,
                        ex -> assertThat(ex.isRetryable()).isTrue());
    }

    @Test
    void providerRateLimitIsReportedAsRetryable() {
        server.expect(method(HttpMethod.GET)).andRespond(withTooManyRequests());

        assertThatThrownBy(() -> provider.search("Burqin", 5))
                .isInstanceOfSatisfying(ExternalServiceException.class,
                        ex -> assertThat(ex.isRetryable()).isTrue());
    }

    @Test
    void clientErrorIsNotRetryable() {
        server.expect(method(HttpMethod.GET)).andRespond(withBadRequest());

        assertThatThrownBy(() -> provider.search("Burqin", 5))
                .isInstanceOfSatisfying(ExternalServiceException.class,
                        ex -> assertThat(ex.isRetryable()).isFalse());
    }

    @Test
    void networkTimeoutIsReportedAsRetryable() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(() -> provider.search("Burqin", 5))
                .isInstanceOfSatisfying(ExternalServiceException.class,
                        ex -> assertThat(ex.isRetryable()).isTrue());
    }

    @Test
    void invalidCoordinatesAreNotRetryable() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withSuccess("[{\"display_name\":\"X\",\"lat\":\"abc\",\"lon\":\"35\"}]",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider.search("X", 5))
                .isInstanceOfSatisfying(ExternalServiceException.class,
                        ex -> assertThat(ex.isRetryable()).isFalse());
    }
}