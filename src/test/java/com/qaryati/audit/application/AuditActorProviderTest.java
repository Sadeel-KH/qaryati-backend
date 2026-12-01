
package com.qaryati.audit.application;

import com.qaryati.security.application.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuditActorProviderTest {

    private final AuditActorProvider auditActorProvider = new AuditActorProvider();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void currentActorId_returnsAuthenticatedUserDatabaseId() {
        AuthenticatedUser user = new AuthenticatedUser(
                42L,
                "user@qaryati.com",
                Set.of("ADMIN"),
                Set.of("POPULATION_VERIFY")
        );

        var authentication =
                new UsernamePasswordAuthenticationToken(user, null, Set.of());

        SecurityContextHolder.getContext().setAuthentication(authentication);

        Optional<Long> result = auditActorProvider.currentActorId();

        assertTrue(result.isPresent());
        assertEquals(42L, result.get());
    }

    @Test
    void currentActorId_returnsEmptyWhenNoAuthenticationExists() {
        SecurityContextHolder.clearContext();

        Optional<Long> result = auditActorProvider.currentActorId();

        assertTrue(result.isEmpty());
    }

    @Test
    void currentActorId_returnsEmptyWhenPrincipalIsNotAuthenticatedUser() {
        var authentication =
                new UsernamePasswordAuthenticationToken(
                        "ordinary-user",
                        null,
                        Set.of()
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        Optional<Long> result = auditActorProvider.currentActorId();

        assertTrue(result.isEmpty());
    }
}
