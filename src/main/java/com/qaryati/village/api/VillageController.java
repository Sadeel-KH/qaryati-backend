package com.qaryati.village.api;

import com.qaryati.village.application.VillageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/villages")
public class VillageController {

    private final VillageService service;

    public VillageController(VillageService service) {
        this.service = service;
    }

    @Operation(summary = "Create a village",
            description = "Creates a new village under a governorate, optionally linked to a local authority "
                    + "that must belong to the same governorate. Latitude and longitude must be sent together.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Village created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input or local authority belongs to another governorate"),
            @ApiResponse(responseCode = "404", description = "Governorate or local authority not found")
    })
    @PostMapping
    @PreAuthorize("hasAuthority('VILLAGE_CREATE')")
    public ResponseEntity<VillageResponse> create(@Valid @RequestBody VillageCreateRequest request) {
        VillageResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Get a village by id",
            description = "Returns the details of one active (not deleted) village.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Village retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/{id}")
    public VillageResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Find nearby villages",
            description = "Returns villages within radiusKm (0 to 200) of the given village, "
                    + "sorted by distance. limit must be between 1 and 50.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nearby villages retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid radius, limit, or missing village coordinates"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/{id}/nearby")
    public List<NearbyVillageResponse> nearby(@PathVariable Long id,
                                              @RequestParam(defaultValue = "20") double radiusKm,
                                              @RequestParam(defaultValue = "10") int limit) {
        return service.nearby(id, radiusKm, limit);
    }

    @Operation(summary = "Update a village",
            description = "Updates a village. The request must carry the current version; "
                    + "a stale version is rejected with 409.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Village updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input or local authority belongs to another governorate"),
            @ApiResponse(responseCode = "404", description = "Village, governorate, or local authority not found"),
            @ApiResponse(responseCode = "409", description = "Village was modified by another request")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    public VillageResponse update(@PathVariable Long id,
                                  @Valid @RequestBody VillageUpdateRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete a village",
            description = "Soft-deletes a village: it is hidden from all queries but kept in the database.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Village deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('VILLAGE_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @Operation(summary = "Search villages",
            description = "Searches villages by name (q), optionally filtered by governorate. "
                    + "Supports paging (page, size up to 100) and sorting "
                    + "(sortBy: nameAr, nameEn, createdAt, updatedAt; direction: asc or desc).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Villages retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid search, pagination, or sorting parameters")
    })
    @GetMapping
    public VillagePageResponse search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long governorateId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nameAr") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        return service.search(q, governorateId, page, size, sortBy, direction);
    }
}