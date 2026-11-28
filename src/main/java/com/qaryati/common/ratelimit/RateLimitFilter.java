/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.common.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.qaryati.common.error.RateLimitExceededException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.time.Duration;

/**
 * Per-client-IP rate limiting. Login/register get a much stricter bucket (brute-force protection).
 * NOT a @Component on purpose: it is added inside the Spring Security chain (see SecurityConfig).
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final RateLimitProperties props;
    private final HandlerExceptionResolver resolver;
    private final Cache<String, TokenBucket> apiBuckets = newCache();
    private final Cache<String, TokenBucket> authBuckets = newCache();

    public RateLimitFilter(RateLimitProperties props, HandlerExceptionResolver resolver) {
        this.props = props;
        this.resolver = resolver;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !props.enabled() || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        boolean authAttempt = "POST".equalsIgnoreCase(request.getMethod())
                && request.getRequestURI().startsWith("/api/v1/auth/");
        RateLimitProperties.Rule rule = authAttempt ? props.login() : props.api();
        Cache<String, TokenBucket> buckets = authAttempt ? authBuckets : apiBuckets;

        // getRemoteAddr(): X-Forwarded-For is spoofable, so it is not trusted unless a proxy is configured
        TokenBucket bucket = buckets.get(request.getRemoteAddr(),
                ip -> new TokenBucket(rule.capacity(), rule.refillPerMinute() / 60.0));

        if (bucket.tryConsume()) {
            chain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded: {} {}", request.getMethod(), request.getRequestURI());
            resolver.resolveException(request, response, null,
                    new RateLimitExceededException(bucket.secondsUntilNextToken()));
        }
    }

    private static Cache<String, TokenBucket> newCache() {
        return Caffeine.newBuilder()
                .maximumSize(10_000)                       // bounded memory
                .expireAfterAccess(Duration.ofMinutes(10)) // idle clients are forgotten
                .build();
    }
}