/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "qaryati.geocoding")
public record GeocodingProperties(
        String baseUrl,
         String apiKey,
        String userAgent,
        String countryCodes,
        int connectTimeoutMs,
        int readTimeoutMs,
        int maxAttempts,
        int initialBackoffMs,
        double maxRequestsPerSecond) {
}