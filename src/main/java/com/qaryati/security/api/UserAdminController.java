/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.api;

import com.qaryati.security.application.UserAdminService;
import com.qaryati.security.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserAdminController {

    private final UserAdminService service;

    public UserAdminController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    public UserPageResponse list(@RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        Page<UserResponse> result = service.list(page, size).map(UserResponse::from);
        return new UserPageResponse(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest request) {
        return UserResponse.from(service.changeRole(id, request.role()));
    }

    @PatchMapping("/{id}/enabled")
    public UserResponse setEnabled(@PathVariable Long id, @Valid @RequestBody ChangeEnabledRequest request) {
        return UserResponse.from(service.setEnabled(id, request.enabled()));
    }

    public record ChangeRoleRequest(@NotNull Role role) {
    }

    public record ChangeEnabledRequest(@NotNull Boolean enabled) {
    }

    public record UserPageResponse(List<UserResponse> content, int page, int size,
                                   long totalElements, int totalPages) {
    }
}
