
package com.qaryati.security;

import com.qaryati.security.domain.Permission;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.PermissionRepository;
import com.qaryati.security.infra.RoleRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class SecurityTestDataSeeder {

    private final RoleRepository roles;
    private final PermissionRepository permissions;

    public SecurityTestDataSeeder(
            RoleRepository roles,
            PermissionRepository permissions) {
        this.roles = roles;
        this.permissions = permissions;
    }

    public void seed() {

        String[] permissionNames = {
                "VILLAGE_CREATE",
                "VILLAGE_UPDATE",
                "VILLAGE_DELETE",
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "POPULATION_VERIFY",
                "POPULATION_DELETE",
                "SOURCE_CREATE",
                "SOURCE_UPDATE",
                "SOURCE_DELETE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE",
                "CONTENT_VERIFY",
                "CONTENT_DELETE",
                "GEOCODING_USE",
                "AUDIT_READ",
                "USER_MANAGE"
        };

        for (String permissionName : permissionNames) {
            if (!permissions.existsByName(permissionName)) {
                permissions.save(new Permission(permissionName, "Test permission"));
            }
        }

        Map<String, Permission> permissionMap = new HashMap<>();

        for (Permission permission : permissions.findAll()) {
            permissionMap.put(permission.getName(), permission);
        }

        Set<String> allPermissions = Set.of(permissionNames);

        Set<String> contributorPermissions = Set.of(
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "SOURCE_CREATE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE"
        );

        Set<String> editorPermissions = Set.of(
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "SOURCE_CREATE",
                "SOURCE_UPDATE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE",
                "VILLAGE_CREATE",
                "VILLAGE_UPDATE",
                "GEOCODING_USE"
        );

        Set<String> reviewerPermissions = Set.of(
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "SOURCE_CREATE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE",
                "POPULATION_VERIFY",
                "CONTENT_VERIFY",
                "GEOCODING_USE",
                "AUDIT_READ"
        );

        saveRole(Role.ADMIN, "Administrator", allPermissions, permissionMap);
        saveRole(Role.REVIEWER, "Reviewer", reviewerPermissions, permissionMap);
        saveRole(Role.EDITOR, "Editor", editorPermissions, permissionMap);
        saveRole(Role.CONTRIBUTOR, "Contributor", contributorPermissions, permissionMap);
    }

    private void saveRole(
            String roleName,
            String description,
            Set<String> permissionNames,
            Map<String, Permission> permissionMap) {

        Role role = roles.findByName(roleName)
                .orElseGet(() -> new Role(roleName, description));

        role.setDescription(description);
        role.getPermissions().clear();

        for (String permissionName : permissionNames) {
            Permission permission = permissionMap.get(permissionName);

            if (permission == null) {
                throw new IllegalStateException(
                        "Missing test permission: " + permissionName
                );
            }

            role.getPermissions().add(permission);
        }

        roles.save(role);
    }
}
