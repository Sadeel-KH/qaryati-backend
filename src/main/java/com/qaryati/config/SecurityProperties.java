/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "qaryati.security")
public record SecurityProperties(int bcryptStrength, Jwt jwt, Cors cors, BootstrapAdmin bootstrapAdmin) {

    public record Jwt(String secret, String issuer, long expirationMinutes) {
    }

    public record Cors(List<String> allowedOrigins, long maxAgeSeconds) {
        public Cors {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }

    public record BootstrapAdmin(String username, String password) {
    }
}