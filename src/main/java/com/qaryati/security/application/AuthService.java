/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.InvalidCredentialsException;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    // used when the username does not exist, so response time doesn't reveal which usernames exist
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder,
                       JwtService jwtService, AuditService auditService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.dummyHash = passwordEncoder.encode("timing-equalization-only");
    }

    // Self-registration always creates the least privileged writer role.
    @Transactional
    public AppUser register(String username, String rawPassword) {
        String normalized = AppUser.normalizeUsername(username);
        if (users.existsByUsername(normalized)) {
            throw new IllegalStateException("Username is already taken");
        }

        AppUser saved = users.save(
                new AppUser(normalized, passwordEncoder.encode(rawPassword), Role.CONTRIBUTOR));

        // NOTE: the audit snapshot never contains the password or its hash
        auditService.record(AuditEntityType.USER, saved.getId(), AuditAction.CREATE,
                saved.getId(), null, snapshot(saved));
        log.info("User registered id={}", saved.getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public LoginResult login(String username, String rawPassword) {
        AppUser user = users.findByUsername(AppUser.normalizeUsername(username)).orElse(null);

        String hashToCheck = user != null ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(rawPassword, hashToCheck);

        // one generic error for: unknown user, wrong password, disabled account
        if (user == null || !passwordMatches || !user.isEnabled()) {
            log.warn("Failed login attempt");   // we do not log the typed username (it may be a typed password)
            throw new InvalidCredentialsException();
        }

        log.info("User logged in id={}", user.getId());
        return new LoginResult(jwtService.issue(user), user);
    }

    private static ObjectNode snapshot(AppUser user) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("username", user.getUsername());
        node.put("role", user.getRole().name());
        node.put("enabled", user.isEnabled());
        return node;
    }

    public record LoginResult(JwtService.IssuedToken token, AppUser user) {
    }
}
