/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.api;

import com.qaryati.security.application.UserAdminService;
import com.qaryati.security.domain.AccountStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasAuthority('USER_MANAGE')")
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

    @PutMapping("/{id}/roles")
    public UserResponse changeRoles(@PathVariable Long id, @Valid @RequestBody ChangeRolesRequest request) {
        return UserResponse.from(service.changeRoles(id, request.roles()));
    }

    @PatchMapping("/{id}/status")
    public UserResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return UserResponse.from(service.changeStatus(id, request.status()));
    }

    public record ChangeRolesRequest(@NotEmpty Set<@NotBlank String> roles) {
    }

    public record ChangeStatusRequest(@NotNull AccountStatus status) {
    }

    public record UserPageResponse(List<UserResponse> content, int page, int size,
                                   long totalElements, int totalPages) {
    }
}