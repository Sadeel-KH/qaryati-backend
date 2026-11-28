/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.qaryati.common.error.InvalidRefreshTokenException;
import com.qaryati.config.SecurityProperties;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.RefreshToken;
import com.qaryati.security.infra.RefreshTokenRepository;
import com.qaryati.security.infra.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class RefreshTokenServiceTest {

    private static final SecurityProperties PROPS = new SecurityProperties(4,
            new SecurityProperties.Jwt("unused-secret-0123456789-abcdefghijk", "qaryati", 15, 7),
            new SecurityProperties.Cors(List.of(), 3600),
            new SecurityProperties.BootstrapAdmin("", ""));

    @Autowired
    private RefreshTokenRepository repository;
    @Autowired
    private UserRepository users;

    private RefreshTokenService service;
    private AppUser user;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(repository, PROPS, Clock.systemDefaultZone());
        user = users.save(new AppUser("token-user@example.com", "hash", Set.of()));
    }

    @Test
    void onlyTheHashOfTheTokenIsStored() {
        RefreshTokenService.IssuedRefreshToken issued = service.issueForNewSession(user);

        assertThat(repository.findAll()).extracting(RefreshToken::getTokenHash)
                .containsExactly(RefreshTokenService.hash(issued.value()))
                .doesNotContain(issued.value());
    }

    @Test
    void rotationRevokesTheOldTokenAndIssuesANewOne() {
        RefreshTokenService.IssuedRefreshToken first = service.issueForNewSession(user);

        RefreshTokenService.Rotation rotation = service.rotate(first.value());

        assertThat(rotation.refreshToken().value()).isNotEqualTo(first.value());
        assertThat(repository.findByTokenHash(RefreshTokenService.hash(first.value())))
                .get().extracting(RefreshToken::isRevoked).isEqualTo(true);
        assertThat(repository.findByTokenHash(RefreshTokenService.hash(rotation.refreshToken().value())))
                .get().extracting(RefreshToken::isRevoked).isEqualTo(false);
    }

    @Test
    void reusingARotatedTokenRevokesTheWholeFamily() {
        RefreshTokenService.IssuedRefreshToken first = service.issueForNewSession(user);
        RefreshTokenService.IssuedRefreshToken second = service.rotate(first.value()).refreshToken();

        assertThatThrownBy(() -> service.rotate(first.value())).isInstanceOf(InvalidRefreshTokenException.class);

        // the legitimate newest token is dead too: someone replayed an old token
        assertThat(repository.findByTokenHash(RefreshTokenService.hash(second.value())))
                .get().extracting(RefreshToken::isRevoked).isEqualTo(true);
        assertThatThrownBy(() -> service.rotate(second.value())).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        RefreshTokenService.IssuedRefreshToken issued = service.issueForNewSession(user);
        Clock tenDaysLater = Clock.fixed(Instant.now().plus(Duration.ofDays(10)), ZoneOffset.systemDefault());
        RefreshTokenService later = new RefreshTokenService(repository, PROPS, tenDaysLater);

        assertThatThrownBy(() -> later.rotate(issued.value())).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void unknownTokenIsRejected() {
        assertThatThrownBy(() -> service.rotate("not-a-real-token")).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void logoutRevokesTheSessionAndUnknownTokensAreIgnored() {
        RefreshTokenService.IssuedRefreshToken issued = service.issueForNewSession(user);

        service.revoke(issued.value());
        service.revoke("not-a-real-token");   // must not throw

        assertThatThrownBy(() -> service.rotate(issued.value())).isInstanceOf(InvalidRefreshTokenException.class);
    }
}