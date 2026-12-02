package com.qaryati.heritage.api;

import com.qaryati.heritage.application.HistoricalEventService;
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

    @GetMapping("/villages/{villageId}/events")
    public Page<HistoricalEventResponse> listByVillage(@PathVariable Long villageId,
                                                       @PageableDefault(size = 20, sort = "eventYear") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @GetMapping("/events/{id}")
    public HistoricalEventResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/events")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<HistoricalEventResponse> create(@Valid @RequestBody HistoricalEventRequest request,
                                                          Principal principal) {
        String username = principal != null ? principal.getName() : null;
        HistoricalEventResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/events/" + created.id())).body(created);
    }

    @PutMapping("/events/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public HistoricalEventResponse update(@PathVariable Long id, @Valid @RequestBody HistoricalEventRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/events/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}