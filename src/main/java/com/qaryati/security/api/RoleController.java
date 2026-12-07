package com.qaryati.security.api;

import com.qaryati.security.application.UserAdminService;
import com.qaryati.security.domain.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

    @Operation(summary = "List roles",
            description = "Returns all roles with their descriptions and permissions. "
                    + "Requires the USER_MANAGE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Roles retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing USER_MANAGE permission")
    })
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