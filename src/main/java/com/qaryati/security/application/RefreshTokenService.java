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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Refresh tokens are opaque random strings (not JWTs). Only their SHA-256 hash is stored.
 * Every use rotates the token (old one revoked, new one issued). Presenting an already
 * revoked token means it was stolen or replayed, so the whole family is revoked.
 */
@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final SecurityProperties props;
    private final Clock clock;

    @Autowired
    public RefreshTokenService(RefreshTokenRepository repository, SecurityProperties props) {
        this(repository, props, Clock.systemDefaultZone());
    }

    // visible for tests
    RefreshTokenService(RefreshTokenRepository repository, SecurityProperties props, Clock clock) {
        this.repository = repository;
        this.props = props;
        this.clock = clock;
    }

    /** Starts a new login session (new token family). */
    @Transactional
    public IssuedRefreshToken issueForNewSession(AppUser user) {
        return create(user, UUID.randomUUID().toString());
    }

    /**
     * noRollbackFor is essential: when reuse is detected we revoke the family AND throw.
     * Without it the revocation would be rolled back together with the exception.
     */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotation rotate(String rawToken) {
        RefreshToken current = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        LocalDateTime now = LocalDateTime.now(clock);

        if (current.isRevoked()) {
            repository.revokeFamily(current.getFamilyId(), now);
            log.warn("Refresh token reuse detected: token family revoked");
            throw new InvalidRefreshTokenException();
        }
        if (current.isExpired(now)) {
            throw new InvalidRefreshTokenException();
        }
        AppUser user = current.getUser();
        if (!user.isActive()) {
            repository.revokeFamily(current.getFamilyId(), now);
            throw new InvalidRefreshTokenException();
        }

        current.setRevokedAt(now);
        IssuedRefreshToken next = create(user, current.getFamilyId());
        return new Rotation(user, next);
    }

    /** Logout: revokes the whole session. Unknown tokens are ignored (idempotent, reveals nothing). */
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> repository.revokeFamily(token.getFamilyId(), LocalDateTime.now(clock)));
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        repository.revokeAllForUser(userId, LocalDateTime.now(clock));
    }

    private IssuedRefreshToken create(AppUser user, String familyId) {
        byte[] bytes = new byte[32];                       // 256 bits of randomness
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        LocalDateTime now = LocalDateTime.now(clock);
        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(hash(raw));
        entity.setFamilyId(familyId);
        entity.setCreatedAt(now);
        entity.setExpiresAt(now.plusDays(props.jwt().refreshTokenDays()));
        repository.save(entity);
        return new IssuedRefreshToken(raw, entity.getExpiresAt());
    }

    public static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public record IssuedRefreshToken(String value, LocalDateTime expiresAt) {
    }

    public record Rotation(AppUser user, IssuedRefreshToken refreshToken) {
    }
}