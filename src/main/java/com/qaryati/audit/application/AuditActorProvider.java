package com.qaryati.audit.application;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AuditActorProvider {

    public Optional<Long> currentActorId() {
        return Optional.empty();
    }
}
