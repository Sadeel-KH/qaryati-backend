package com.qaryati.config;

import com.qaryati.common.ratelimit.RateLimitFilter;
import com.qaryati.common.ratelimit.RateLimitProperties;
import com.qaryati.security.api.SecurityErrorHandlers;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties({SecurityProperties.class, RateLimitProperties.class})
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String REVIEWER = "REVIEWER";
    private static final String EDITOR = "EDITOR";
    private static final String CONTRIBUTOR = "CONTRIBUTOR";

    @Bean
    public PasswordEncoder passwordEncoder(SecurityProperties props) {
        return new BCryptPasswordEncoder(props.bcryptStrength());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityErrorHandlers errorHandlers,
            @Qualifier("corsConfigurationSource") CorsConfigurationSource corsSource,   // changed: pick our bean by name
            RateLimitProperties rateLimitProps,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)            // stateless API, no cookies
            .cors(cors -> cors.configurationSource(corsSource))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .exceptionHandling(e -> e
                .authenticationEntryPoint(errorHandlers)
                .accessDeniedHandler(errorHandlers))
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                .authenticationEntryPoint(errorHandlers)
                .accessDeniedHandler(errorHandlers))
            // PR3 (rate limiting): runs before token processing so brute force is throttled early
            .addFilterBefore(new RateLimitFilter(rateLimitProps, resolver), BearerTokenAuthenticationFilter.class)
            // ORDER MATTERS: first match wins. This block IS the permissions table.
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()

                .requestMatchers("/api/v1/users/**").hasRole(ADMIN)
                .requestMatchers("/api/v1/geocoding/**").hasAnyRole(EDITOR, REVIEWER, ADMIN)

                .requestMatchers(HttpMethod.PATCH,
                        "/api/v1/population-records/*/verify",
                        "/api/v1/population-records/*/reject").hasAnyRole(REVIEWER, ADMIN)

                .requestMatchers(HttpMethod.POST, "/api/v1/villages/**").hasAnyRole(EDITOR, ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/v1/villages/**").hasAnyRole(EDITOR, ADMIN)
                .requestMatchers(HttpMethod.PATCH, "/api/v1/villages/**").hasAnyRole(EDITOR, ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/v1/sources/**").hasAnyRole(EDITOR, ADMIN)

                .requestMatchers(HttpMethod.DELETE, "/api/v1/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/v1/**").permitAll()

                // default for any other write: must be at least a contributor
                .requestMatchers(HttpMethod.POST, "/api/v1/**").hasAnyRole(CONTRIBUTOR, EDITOR, REVIEWER, ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/v1/**").hasAnyRole(CONTRIBUTOR, EDITOR, REVIEWER, ADMIN)
                .requestMatchers(HttpMethod.PATCH, "/api/v1/**").hasAnyRole(CONTRIBUTOR, EDITOR, REVIEWER, ADMIN)

                .anyRequest().denyAll());

        return http.build();
    }

    // Maps the "roles" claim of the JWT to ROLE_* authorities
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(SecurityProperties props) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(props.cors().allowedOrigins());   // explicit allow-list, no "*"
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Request-Id"));
        cors.setExposedHeaders(List.of("X-Request-Id", "Retry-After"));
        cors.setAllowCredentials(false);                          // token in header, not cookie
        cors.setMaxAge(props.cors().maxAgeSeconds());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}