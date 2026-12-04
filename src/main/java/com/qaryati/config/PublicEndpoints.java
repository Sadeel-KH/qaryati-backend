/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.config;

/**
 * The ONLY endpoints reachable without a token. Everything else under /api/v1 needs authentication,
 * and every non-public handler must carry @PreAuthorize (enforced by EndpointSecurityInventoryTest).
 * When a module adds a public read endpoint it must be added here explicitly (in the same PR).
 */
public final class PublicEndpoints {

    private PublicEndpoints() {
    }

    public static final String[] AUTH_POST = {
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout"
    };

    public static final String[] GET = {
            "/api/v1/villages/**",
            "/api/v1/population-records/**",
            "/api/v1/sources/**",
            "/api/v1/map/villages",
            "/api/v1/map/landmarks",
            "/api/v1/map/governorates",
            // Added by Member 4 (Content module): public read access to history events, landmarks,
            // heritage items, economic activities and facilities.
            // Create, update and delete stay protected by @PreAuthorize (CONTENT_* permissions).
            "/api/v1/landmarks/**",
            "/api/v1/events/**",
            "/api/v1/heritage-items/**",
            "/api/v1/economic-activities/**",
            "/api/v1/facilities/**"
    };
}