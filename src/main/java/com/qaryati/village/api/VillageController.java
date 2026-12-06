package com.qaryati.village.api;
import java.util.List;

import com.qaryati.village.application.VillageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/villages")
public class VillageController {

    private final VillageService service;

    public VillageController(VillageService service) {
        this.service = service;
    }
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
    @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Village retrieved successfully"),
    @ApiResponse(responseCode = "404", description = "Village not found")
})

    @GetMapping("/{id}")
    public VillageResponse get(@PathVariable Long id) {
        return service.get(id);
    }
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
