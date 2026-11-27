/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdminService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository users;
    private final AuditService auditService;
    private final AuditActorProvider actorProvider;

    public UserAdminService(UserRepository users, AuditService auditService, AuditActorProvider actorProvider) {
        this.users = users;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    @Transactional(readOnly = true)
    public Page<AppUser> list(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return users.findAll(PageRequest.of(Math.max(page, 0), safeSize, Sort.by("id")));
    }

    @Transactional
    public AppUser changeRole(Long id, Role newRole) {
        AppUser user = find(id);
        preventSelfChange(user);
        if (user.getRole() == newRole) {
            return user;
        }
        ObjectNode before = node("role", user.getRole().name());
        user.setRole(newRole);
        AppUser saved = users.save(user);
        // changedBy = null -> AuditService takes the current admin from the JWT
        auditService.record(AuditEntityType.USER, saved.getId(), AuditAction.UPDATE,
                null, before, node("role", saved.getRole().name()));
        return saved;
    }

    @Transactional
    public AppUser setEnabled(Long id, boolean enabled) {
        AppUser user = find(id);
        preventSelfChange(user);
        if (user.isEnabled() == enabled) {
            return user;
        }
        ObjectNode before = JsonNodeFactory.instance.objectNode().put("enabled", user.isEnabled());
        user.setEnabled(enabled);
        AppUser saved = users.save(user);
        auditService.record(AuditEntityType.USER, saved.getId(), AuditAction.UPDATE,
                null, before, JsonNodeFactory.instance.objectNode().put("enabled", saved.isEnabled()));
        return saved;
    }

    private AppUser find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    // an admin must not lock himself out
    private void preventSelfChange(AppUser target) {
        actorProvider.currentActorId()
                .filter(actorId -> actorId.equals(target.getId()))
                .ifPresent(actorId -> {
                    throw new IllegalStateException("Administrators cannot change their own role or status");
                });
    }

    private static ObjectNode node(String field, String value) {
        return JsonNodeFactory.instance.objectNode().put(field, value);
    }
}