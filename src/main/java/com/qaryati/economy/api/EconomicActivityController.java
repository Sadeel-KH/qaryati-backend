package com.qaryati.economy.api;

import com.qaryati.economy.application.EconomicActivityService;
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
public class EconomicActivityController {

    private final EconomicActivityService service;

    public EconomicActivityController(EconomicActivityService service) {
        this.service = service;
    }

    @Operation(summary = "List economic activities of a village",
            description = "Returns a page of the economic activities of a village. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Economic activities retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/villages/{villageId}/economic-activities")
    public Page<EconomicActivityResponse> listByVillage(@PathVariable Long villageId,
                                                        @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @Operation(summary = "Get an economic activity",
            description = "Returns a single economic activity by its id. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Economic activity retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Economic activity not found")
    })
    @GetMapping("/economic-activities/{id}")
    public EconomicActivityResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create an economic activity",
            description = "Adds an economic activity to a village. Requires the CONTENT_CREATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Economic activity created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid economic activity data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_CREATE permission")
    })
    @PostMapping("/economic-activities")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<EconomicActivityResponse> create(@Valid @RequestBody EconomicActivityRequest request,
                                                           Principal principal) {
        String username = principal != null ? principal.getName() : null;
        EconomicActivityResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/economic-activities/" + created.id())).body(created);
    }

    @Operation(summary = "Update an economic activity",
            description = "Replaces the details of an economic activity. Requires the CONTENT_UPDATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Economic activity updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid economic activity data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_UPDATE permission"),
            @ApiResponse(responseCode = "404", description = "Economic activity not found")
    })
    @PutMapping("/economic-activities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public EconomicActivityResponse update(@PathVariable Long id, @Valid @RequestBody EconomicActivityRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete an economic activity",
            description = "Deletes an economic activity. Requires the CONTENT_DELETE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Economic activity deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_DELETE permission"),
            @ApiResponse(responseCode = "404", description = "Economic activity not found")
    })
    @DeleteMapping("/economic-activities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}