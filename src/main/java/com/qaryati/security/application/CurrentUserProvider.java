/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Reusable way for any module to ask "who is the authenticated user?". */
@Component
public class CurrentUserProvider {

    public Optional<AuthenticatedUser> currentUser() {
        return fromContext();
    }

    public Optional<Long> currentUserId() {
        return fromContext().map(AuthenticatedUser::id);
    }

    public Long requireCurrentUserId() {
        return currentUserId().orElseThrow(
                () -> new AuthenticationCredentialsNotFoundException("No authenticated user"));
    }

    // static so slice tests and classes without Spring wiring (e.g. AuditActorProvider) can use it
    public static Optional<AuthenticatedUser> fromContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }
}