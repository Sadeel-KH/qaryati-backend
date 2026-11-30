/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.api;

import com.qaryati.security.application.UserAdminService;
import com.qaryati.security.domain.Permission;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/roles")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class RoleController {

    private final UserAdminService service;

    public RoleController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<RoleResponse> list() {
        return service.listRoles().stream()
                .map(role -> new RoleResponse(role.getName(), role.getDescription(),
                        role.getPermissions().stream().map(Permission::getName)
                                .collect(Collectors.toCollection(TreeSet::new))))
                .toList();
    }

    public record RoleResponse(String name, String description, Set<String> permissions) {
    }
}