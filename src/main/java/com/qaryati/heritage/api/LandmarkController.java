package com.qaryati.heritage.api;

import com.qaryati.heritage.application.LandmarkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1")
public class LandmarkController {

    private final LandmarkService service;

    public LandmarkController(LandmarkService service) {
        this.service = service;
    }

    @Operation(summary = "List landmarks of a village",
            description = "Returns a page of the landmarks of a village. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Landmarks retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/villages/{villageId}/landmarks")
    public Page<LandmarkResponse> listByVillage(@PathVariable Long villageId,
                                                @PageableDefault(size = 20, sort = "nameAr") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @Operation(summary = "Get a landmark",
            description = "Returns a single landmark by its id. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Landmark retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Landmark not found")
    })
    @GetMapping("/landmarks/{id}")
    public LandmarkResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create a landmark",
            description = "Adds a landmark to a village. The change is written to the audit log. "
                    + "Requires the CONTENT_CREATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Landmark created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid landmark data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_CREATE permission")
    })
    @PostMapping("/landmarks")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<LandmarkResponse> create(@Valid @RequestBody LandmarkRequest request,
                                                   Principal principal) {
        String username = principal != null ? principal.getName() : null;
        LandmarkResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/landmarks/" + created.id())).body(created);
    }

    @Operation(summary = "Update a landmark",
            description = "Replaces the details of a landmark. The change is written to the audit log. "
                    + "Requires the CONTENT_UPDATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Landmark updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid landmark data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_UPDATE permission"),
            @ApiResponse(responseCode = "404", description = "Landmark not found")
    })
    @PutMapping("/landmarks/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public LandmarkResponse update(@PathVariable Long id, @Valid @RequestBody LandmarkRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete a landmark",
            description = "Deletes a landmark. The change is written to the audit log. "
                    + "Requires the CONTENT_DELETE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Landmark deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_DELETE permission"),
            @ApiResponse(responseCode = "404", description = "Landmark not found")
    })
    @DeleteMapping("/landmarks/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}