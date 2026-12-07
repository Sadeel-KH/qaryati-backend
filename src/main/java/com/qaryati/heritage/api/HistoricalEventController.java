package com.qaryati.heritage.api;

import com.qaryati.heritage.application.HistoricalEventService;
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
public class HistoricalEventController {

    private final HistoricalEventService service;

    public HistoricalEventController(HistoricalEventService service) {
        this.service = service;
    }

    @Operation(summary = "List historical events of a village",
            description = "Returns a page of the historical events of a village. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historical events retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/villages/{villageId}/events")
    public Page<HistoricalEventResponse> listByVillage(@PathVariable Long villageId,
                                                       @PageableDefault(size = 20, sort = "eventYear") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @Operation(summary = "Get a historical event",
            description = "Returns a single historical event by its id. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historical event retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Historical event not found")
    })
    @GetMapping("/events/{id}")
    public HistoricalEventResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create a historical event",
            description = "Adds a historical event to a village. The change is written to the audit log. "
                    + "Requires the CONTENT_CREATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Historical event created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid historical event data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_CREATE permission")
    })
    @PostMapping("/events")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<HistoricalEventResponse> create(@Valid @RequestBody HistoricalEventRequest request,
                                                          Principal principal) {
        String username = principal != null ? principal.getName() : null;
        HistoricalEventResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/events/" + created.id())).body(created);
    }

    @Operation(summary = "Update a historical event",
            description = "Replaces the details of a historical event. The change is written to the audit log. "
                    + "Requires the CONTENT_UPDATE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historical event updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid historical event data"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_UPDATE permission"),
            @ApiResponse(responseCode = "404", description = "Historical event not found")
    })
    @PutMapping("/events/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public HistoricalEventResponse update(@PathVariable Long id, @Valid @RequestBody HistoricalEventRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Delete a historical event",
            description = "Deletes a historical event. The change is written to the audit log. "
                    + "Requires the CONTENT_DELETE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Historical event deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing CONTENT_DELETE permission"),
            @ApiResponse(responseCode = "404", description = "Historical event not found")
    })
    @DeleteMapping("/events/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}