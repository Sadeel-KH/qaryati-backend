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
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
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
import java.util.Optional;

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
    private JwtService jwtService;
    @Mock
    private AuditService auditService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, jwtService, auditService);
    }

    @Test
    void registerCreatesContributorWithHashedPasswordAndAuditsWithoutSecrets() {
        when(users.existsByUsername("layan")).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });

        AppUser created = service.register("  Layan ", RAW_PASSWORD);

        assertThat(created.getUsername()).isEqualTo("layan");
        assertThat(created.getRole()).isEqualTo(Role.CONTRIBUTOR);
        assertThat(created.getPasswordHash()).isNotEqualTo(RAW_PASSWORD);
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
    void registerRejectsDuplicateUsername() {
        when(users.existsByUsername("layan")).thenReturn(true);

        assertThatThrownBy(() -> service.register("Layan", RAW_PASSWORD))
                .isInstanceOf(IllegalStateException.class);
        verify(users, never()).save(any());
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        AppUser user = userWithPassword(Role.EDITOR, true);
        JwtService.IssuedToken token = new JwtService.IssuedToken("jwt", Instant.now().plusSeconds(60));
        when(users.findByUsername("layan")).thenReturn(Optional.of(user));
        when(jwtService.issue(user)).thenReturn(token);

        AuthService.LoginResult result = service.login("Layan", RAW_PASSWORD);

        assertThat(result.token()).isEqualTo(token);
        assertThat(result.user()).isSameAs(user);
    }

    @Test
    void loginFailsWithWrongPassword() {
        when(users.findByUsername("layan")).thenReturn(Optional.of(userWithPassword(Role.EDITOR, true)));

        assertThatThrownBy(() -> service.login("layan", "WrongPass1"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(jwtService, never()).issue(any());
    }

    @Test
    void loginFailsForUnknownUserWithTheSameError() {
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("ghost", RAW_PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginFailsForDisabledAccountEvenWithCorrectPassword() {
        when(users.findByUsername("layan")).thenReturn(Optional.of(userWithPassword(Role.EDITOR, false)));

        assertThatThrownBy(() -> service.login("layan", RAW_PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    private AppUser userWithPassword(Role role, boolean enabled) {
        AppUser user = new AppUser("layan", encoder.encode(RAW_PASSWORD), role);
        user.setId(7L);
        user.setEnabled(enabled);
        return user;
    }
}