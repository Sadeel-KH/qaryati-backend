/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "qaryati.security")
public record SecurityProperties(int bcryptStrength, Jwt jwt, Cors cors, BootstrapAdmin bootstrapAdmin) {

    public record Jwt(String secret, String issuer, long accessTokenMinutes, long refreshTokenDays) {
        public Jwt {
            if (issuer == null || issuer.isBlank()) {
                issuer = "qaryati";
            }
            if (accessTokenMinutes <= 0) {
                accessTokenMinutes = 15;
            }
            if (refreshTokenDays <= 0) {
                refreshTokenDays = 7;
            }
            // note: there is deliberately NO default for the secret (JwtConfig fails fast)
        }
    }

    public record Cors(List<String> allowedOrigins, long maxAgeSeconds) {
        public Cors {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }

    public record BootstrapAdmin(String email, String password) {
    }
}