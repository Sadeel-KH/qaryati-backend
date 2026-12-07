package com.qaryati.economy.api;

import com.qaryati.economy.application.FacilityService;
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
public class FacilityController {

    private final FacilityService service;

    public FacilityController(FacilityService service) {
        this.service = service;
    }

    @Operation(summary = "List facilities of a village",
            description = "Returns a page of the facilities of a village. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facilities retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/villages/{villageId}/facilities")
    public Page<FacilityResponse> listByVillage(@PathVariable Long villageId,
                                                @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @Operation(summary = "Get a facility",
            description = "Returns a single facility by its id. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facility retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Facility not found")
    })
    @GetMapping("/facilities/{id}")
    public FacilityResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create a facility",
            description = "Adds a facility to a village. Requires the CONTENT_CREATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Facility created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid facility data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_CREATE permission")
    })
    @PostMapping("/facilities")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<FacilityResponse> create(@Valid @RequestBody FacilityRequest request,
                                                   Principal principal) {
        String username = principal != null ? principal.getName() : null;
        FacilityResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/facilities/" + created.id())).body(created);
    }

    @Operation(summary = "Update a facility",
            description = "Replaces the details of a facility. Requires the CONTENT_UPDATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facility updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid facility data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_UPDATE permission"),
            @ApiResponse(responseCode = "404", description = "Facility not found")
    })
    @PutMapping("/facilities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public FacilityResponse update(@PathVariable Long id, @Valid @RequestBody FacilityRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete a facility",
            description = "Deletes a facility. Requires the CONTENT_DELETE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Facility deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_DELETE permission"),
            @ApiResponse(responseCode = "404", description = "Facility not found")
    })
    @DeleteMapping("/facilities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}