package com.qaryati.audit.application;

import com.qaryati.security.application.AuthenticatedUser;
import com.qaryati.security.application.CurrentUserProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AuditActorProvider {

    // the actor is always the authenticated user's database id, never something from a request body
    public Optional<Long> currentActorId() {
        return CurrentUserProvider.fromContext().map(AuthenticatedUser::id);
    }
}