/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.common.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "qaryati.rate-limit")
public record RateLimitProperties(boolean enabled, Rule api, Rule login) {

    public record Rule(int capacity, int refillPerMinute) {
    }
}