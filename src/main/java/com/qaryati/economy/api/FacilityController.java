package com.qaryati.economy.api;

import com.qaryati.economy.application.FacilityService;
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

    @GetMapping("/villages/{villageId}/facilities")
    public Page<FacilityResponse> listByVillage(@PathVariable Long villageId,
                                                @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @GetMapping("/facilities/{id}")
    public FacilityResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/facilities")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<FacilityResponse> create(@Valid @RequestBody FacilityRequest request,
                                                   Principal principal) {
        String username = principal != null ? principal.getName() : null;
        FacilityResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/facilities/" + created.id())).body(created);
    }

    @PutMapping("/facilities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public FacilityResponse update(@PathVariable Long id, @Valid @RequestBody FacilityRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/facilities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}