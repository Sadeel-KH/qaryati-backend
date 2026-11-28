/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.InvalidCredentialsException;
import com.qaryati.security.domain.AccountStatus;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.security.infra.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String RAW_PASSWORD = "Passw0rd1";

    @Mock
    private UserRepository users;
    @Mock
    private RoleRepository roles;
    @Mock
    private JwtService jwtService;
    @Mock
    private RefreshTokenService refreshTokens;
    @Mock
    private AuditService auditService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final Role contributor = new Role(Role.CONTRIBUTOR, "contributor");
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, roles, encoder, jwtService, refreshTokens, auditService);
    }

    @Test
    void registerCreatesContributorWithHashedPasswordAndAuditsWithoutSecrets() {
        when(users.existsByEmail("layan@example.com")).thenReturn(false);
        when(roles.findByName(Role.CONTRIBUTOR)).thenReturn(Optional.of(contributor));
        when(users.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });

        AppUser created = service.register("  Layan@Example.com ", RAW_PASSWORD);

        assertThat(created.getEmail()).isEqualTo("layan@example.com");
        assertThat(created.roleNames()).containsExactly(Role.CONTRIBUTOR);
        assertThat(created.getPasswordHash()).isNotEqualTo(RAW_PASSWORD).startsWith("$2");
        assertThat(encoder.matches(RAW_PASSWORD, created.getPasswordHash())).isTrue();

        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);
        verify(auditService).record(eq(AuditEntityType.USER), eq(7L), eq(AuditAction.CREATE),
                eq(7L), isNull(), after.capture());
        assertThat(after.getValue().toString())
                .doesNotContain(RAW_PASSWORD)
                .doesNotContain(created.getPasswordHash())
                .doesNotContain("password");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmail("layan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register("Layan@Example.com", RAW_PASSWORD))
                .isInstanceOf(IllegalStateException.class);
        verify(users, never()).save(any());
    }

    @Test
    void loginReturnsAccessAndRefreshTokens() {
        AppUser user = activeUser();
        JwtService.IssuedToken access = new JwtService.IssuedToken("jwt", Instant.now().plusSeconds(60));
        RefreshTokenService.IssuedRefreshToken refresh =
                new RefreshTokenService.IssuedRefreshToken("refresh", LocalDateTime.now().plusDays(7));
        when(users.findByEmail("layan@example.com")).thenReturn(Optional.of(user));
        when(jwtService.issue(user)).thenReturn(access);
        when(refreshTokens.issueForNewSession(user)).thenReturn(refresh);

        AuthService.Session session = service.login("Layan@Example.com", RAW_PASSWORD);

        assertThat(session.accessToken()).isEqualTo(access);
        assertThat(session.refreshToken()).isEqualTo(refresh);
    }

    @Test
    void loginFailsWithWrongPassword() {
        when(users.findByEmail("layan@example.com")).thenReturn(Optional.of(activeUser()));

        assertThatThrownBy(() -> service.login("layan@example.com", "WrongPass1"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(jwtService, never()).issue(any());
    }

    @Test
    void loginFailsForUnknownEmailWithTheSameError() {
        when(users.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("ghost@example.com", RAW_PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginFailsForDisabledOrLockedAccountEvenWithCorrectPassword() {
        for (AccountStatus status : new AccountStatus[]{AccountStatus.DISABLED, AccountStatus.LOCKED}) {
            AppUser user = activeUser();
            user.setStatus(status);
            when(users.findByEmail("layan@example.com")).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> service.login("layan@example.com", RAW_PASSWORD))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
    }

    private AppUser activeUser() {
        AppUser user = new AppUser("layan@example.com", encoder.encode(RAW_PASSWORD), Set.of(contributor));
        user.setId(7L);
        return user;
    }
}