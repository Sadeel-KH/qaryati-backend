package com.qaryati.heritage.api;

import com.qaryati.heritage.application.HeritageItemService;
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
public class HeritageItemController {

    private final HeritageItemService service;

    public HeritageItemController(HeritageItemService service) {
        this.service = service;
    }

    @Operation(summary = "List heritage items of a village",
            description = "Returns a page of the heritage items of a village. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Heritage items retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/villages/{villageId}/heritage-items")
    public Page<HeritageItemResponse> listByVillage(@PathVariable Long villageId,
                                                    @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @Operation(summary = "Get a heritage item",
            description = "Returns a single heritage item by its id. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Heritage item retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Heritage item not found")
    })
    @GetMapping("/heritage-items/{id}")
    public HeritageItemResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create a heritage item",
            description = "Adds a heritage item to a village. The change is written to the audit log. "
                    + "Requires the CONTENT_CREATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Heritage item created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid heritage item data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_CREATE permission")
    })
    @PostMapping("/heritage-items")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<HeritageItemResponse> create(@Valid @RequestBody HeritageItemRequest request,
                                                       Principal principal) {
        String username = principal != null ? principal.getName() : null;
        HeritageItemResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/heritage-items/" + created.id())).body(created);
    }

    @Operation(summary = "Update a heritage item",
            description = "Replaces the details of a heritage item. The change is written to the audit log. "
                    + "Requires the CONTENT_UPDATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Heritage item updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid heritage item data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_UPDATE permission"),
            @ApiResponse(responseCode = "404", description = "Heritage item not found")
    })
    @PutMapping("/heritage-items/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public HeritageItemResponse update(@PathVariable Long id, @Valid @RequestBody HeritageItemRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete a heritage item",
            description = "Deletes a heritage item. The change is written to the audit log. "
                    + "Requires the CONTENT_DELETE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Heritage item deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_DELETE permission"),
            @ApiResponse(responseCode = "404", description = "Heritage item not found")
    })
    @DeleteMapping("/heritage-items/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}