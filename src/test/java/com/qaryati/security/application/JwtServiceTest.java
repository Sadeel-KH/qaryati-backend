package com.qaryati.security.application;

import com.qaryati.config.JwtConfig;
import com.qaryati.config.SecurityProperties;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789-abcdefghij";

    private SecurityProperties props;
    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private AppUser reviewer;

    @BeforeEach
    void setUp() {
        props = propsWith(SECRET, "qaryati");
        JwtConfig config = new JwtConfig();
        encoder = config.jwtEncoder(props);
        decoder = config.jwtDecoder(props);

        Role reviewerRole = new Role(Role.REVIEWER, "Reviewer");
        reviewer = new AppUser("reviewer@example.com", "hash", Set.of(reviewerRole));
        reviewer.setId(42L);
    }

    @Test
    void issuedTokenCarriesUserIdAndRole() {
        String token = new JwtService(encoder, props).issue(reviewer).value();

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("email")).isEqualTo("reviewer@example.com");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("REVIEWER");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("qaryati");
    }

    @Test
    void expiredTokenIsRejected() {
        Clock twoHoursAgo = Clock.fixed(
                Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC);
        String token = new JwtService(encoder, props, twoHoursAgo).issue(reviewer).value();

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = new JwtService(encoder, props).issue(reviewer).value();
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertThatThrownBy(() -> decoder.decode(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        SecurityProperties other =
                propsWith("another-secret-0123456789-abcdefghijk", "qaryati");
        String token = new JwtService(
                new JwtConfig().jwtEncoder(other), other).issue(reviewer).value();

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() {
        SecurityProperties otherIssuer = propsWith(SECRET, "someone-else");
        String token = new JwtService(
                new JwtConfig().jwtEncoder(otherIssuer), otherIssuer).issue(reviewer).value();

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void applicationRefusesToStartWithShortSecret() {
        SecurityProperties weak = propsWith("too-short", "qaryati");

        assertThatThrownBy(() -> new JwtConfig().jwtEncoder(weak))
                .isInstanceOf(IllegalStateException.class);
    }

    private static SecurityProperties propsWith(String secret, String issuer) {
        return new SecurityProperties(
                4,
                new SecurityProperties.Jwt(secret, issuer, 30, 7),
                new SecurityProperties.Cors(List.of(), 3600),
                new SecurityProperties.BootstrapAdmin("", "")
        );
    }
}