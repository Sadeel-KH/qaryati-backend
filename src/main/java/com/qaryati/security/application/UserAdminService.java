/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.security.domain.AccountStatus;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.security.infra.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UserAdminService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenService refreshTokens;
    private final AuditService auditService;
    private final AuditActorProvider actorProvider;

    public UserAdminService(UserRepository users, RoleRepository roles, RefreshTokenService refreshTokens,
                            AuditService auditService, AuditActorProvider actorProvider) {
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    @Transactional(readOnly = true)
    public Page<AppUser> list(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return users.findAll(PageRequest.of(Math.max(page, 0), safeSize, Sort.by("id")));
    }

    @Transactional(readOnly = true)
    public List<Role> listRoles() {
        return roles.findAllByOrderByNameAsc();
    }

    @Transactional
    public AppUser changeRoles(Long id, Set<String> roleNames) {
        AppUser user = find(id);
        preventSelfChange(user);

        Set<Role> newRoles = new HashSet<>();
        for (String name : roleNames) {
            String normalized = name.trim().toUpperCase(Locale.ROOT);
            newRoles.add(roles.findByName(normalized)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + name)));
        }
        if (newRoles.isEmpty()) {
            throw new IllegalArgumentException("A user must have at least one role");
        }
        if (newRoles.equals(user.getRoles())) {
            return user;
        }

        ObjectNode before = rolesNode(user.roleNames());
        user.setRoles(newRoles);
        AppUser saved = users.save(user);
        refreshTokens.revokeAllForUser(saved.getId());   // force re-login with the new roles

        // changedBy = null -> AuditService takes the acting admin from the security context
        auditService.record(AuditEntityType.USER, saved.getId(), AuditAction.UPDATE,
                null, before, rolesNode(saved.roleNames()));
        return saved;
    }

    @Transactional
    public AppUser changeStatus(Long id, AccountStatus newStatus) {
        AppUser user = find(id);
        preventSelfChange(user);
        if (user.getStatus() == newStatus) {
            return user;
        }
        ObjectNode before = JsonNodeFactory.instance.objectNode().put("status", user.getStatus().name());
        user.setStatus(newStatus);
        AppUser saved = users.save(user);
        if (newStatus != AccountStatus.ACTIVE) {
            refreshTokens.revokeAllForUser(saved.getId());
        }
        auditService.record(AuditEntityType.USER, saved.getId(), AuditAction.UPDATE,
                null, before, JsonNodeFactory.instance.objectNode().put("status", saved.getStatus().name()));
        return saved;
    }

    private AppUser find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    // an administrator must not lock himself out or change his own privileges
    private void preventSelfChange(AppUser target) {
        actorProvider.currentActorId()
                .filter(actorId -> actorId.equals(target.getId()))
                .ifPresent(actorId -> {
                    throw new IllegalStateException("Administrators cannot change their own roles or status");
                });
    }

    private static ObjectNode rolesNode(Set<String> names) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        ArrayNode array = node.putArray("roles");
        names.forEach(array::add);
        return node;
    }
}