package com.qaryati.security.api;

import com.qaryati.security.application.UserAdminService;
import com.qaryati.security.domain.AccountStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

    @Operation(summary = "List users",
            description = "Returns a page of users. page starts at 0 and size defaults to 20. "
                    + "Requires the USER_MANAGE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Users retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing USER_MANAGE permission")
    })
    @GetMapping
    public UserPageResponse list(@RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        Page<UserResponse> result = service.list(page, size).map(UserResponse::from);
        return new UserPageResponse(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Operation(summary = "Change user roles",
            description = "Replaces the roles of a user. The list of roles must not be empty. "
                    + "Requires the USER_MANAGE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Roles changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid roles"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing USER_MANAGE permission"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    @PutMapping("/{id}/roles")
    public UserResponse changeRoles(@PathVariable Long id, @Valid @RequestBody ChangeRolesRequest request) {
        return UserResponse.from(service.changeRoles(id, request.roles()));
    }

    @Operation(summary = "Change user status",
            description = "Changes the account status of a user. Requires the USER_MANAGE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid status"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing USER_MANAGE permission"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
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