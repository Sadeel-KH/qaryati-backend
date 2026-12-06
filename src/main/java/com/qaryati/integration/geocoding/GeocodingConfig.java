package com.qaryati.integration.geocoding;

import com.qaryati.common.ratelimit.TokenBucket;
import com.qaryati.integration.support.RetryExecutor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(GeocodingProperties.class)
public class GeocodingConfig {

    @Bean("geocodingRestClient")
    RestClient geocodingRestClient(GeocodingProperties props) {   // changed: no RestClient.Builder injection
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(props.connectTimeoutMs()))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(props.readTimeoutMs()));

        return RestClient.builder()                                // changed: create the builder here
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, props.userAgent())  // required by Nominatim policy
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .build();
    }

    @Bean
    RetryExecutor geocodingRetryExecutor(GeocodingProperties props) {
        return new RetryExecutor(props.maxAttempts(), Duration.ofMillis(props.initialBackoffMs()),
                2.0, RetryExecutor.THREAD_SLEEP);
    }

    @Bean
    TokenBucket geocodingRateLimiter(GeocodingProperties props) {
        int capacity = (int) Math.max(1, Math.ceil(props.maxRequestsPerSecond()));
        return new TokenBucket(capacity, props.maxRequestsPerSecond());
    }
}