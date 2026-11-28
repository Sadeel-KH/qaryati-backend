/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.InvalidCredentialsException;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.security.infra.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;
    private final AuditService auditService;
    // checked when the email does not exist, so response time doesn't reveal which emails exist
    private final String dummyHash;

    public AuthService(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokens, AuditService auditService) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokens = refreshTokens;
        this.auditService = auditService;
        this.dummyHash = passwordEncoder.encode("timing-equalization-only");
    }

    // The role is NOT a parameter: nobody can choose a privileged role at registration.
    @Transactional
    public AppUser register(String email, String rawPassword) {
        String normalized = AppUser.normalizeEmail(email);
        if (users.existsByEmail(normalized)) {
            throw new IllegalStateException("Email is already registered");
        }
        Role contributor = roles.findByName(Role.CONTRIBUTOR).orElseThrow(
                () -> new IllegalStateException("Default role CONTRIBUTOR is not configured"));

        AppUser saved = users.save(new AppUser(normalized, passwordEncoder.encode(rawPassword), Set.of(contributor)));

        // the audit snapshot never contains the password or its hash
        auditService.record(AuditEntityType.USER, saved.getId(), AuditAction.CREATE,
                saved.getId(), null, snapshot(saved));
        log.info("User registered id={}", saved.getId());
        return saved;
    }

    @Transactional
    public Session login(String email, String rawPassword) {
        AppUser user = users.findByEmail(AppUser.normalizeEmail(email)).orElse(null);

        String hashToCheck = user != null ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(rawPassword, hashToCheck);

        // one generic error for: unknown email, wrong password, disabled/locked account
        if (user == null || !passwordMatches || !user.isActive()) {
            log.warn("Failed login attempt");   // the typed email is not logged
            throw new InvalidCredentialsException();
        }

        log.info("User logged in id={}", user.getId());
        return new Session(jwtService.issue(user), refreshTokens.issueForNewSession(user), user);
    }

    // not @Transactional on purpose: RefreshTokenService.rotate owns the transaction
    public Session refresh(String rawRefreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokens.rotate(rawRefreshToken);
        return new Session(jwtService.issue(rotation.user()), rotation.refreshToken(), rotation.user());
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.revoke(rawRefreshToken);
    }

    private static ObjectNode snapshot(AppUser user) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("email", user.getEmail());
        node.put("status", user.getStatus().name());
        ArrayNode roleNames = node.putArray("roles");
        user.roleNames().forEach(roleNames::add);
        return node;
    }

    public record Session(JwtService.IssuedToken accessToken,
                          RefreshTokenService.IssuedRefreshToken refreshToken,
                          AppUser user) {
    }
}