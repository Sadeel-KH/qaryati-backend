package com.qaryati.economy.api;

import com.qaryati.economy.application.EconomicActivityService;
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

    @GetMapping("/villages/{villageId}/economic-activities")
    public Page<EconomicActivityResponse> listByVillage(@PathVariable Long villageId,
                                                        @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @GetMapping("/economic-activities/{id}")
    public EconomicActivityResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/economic-activities")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<EconomicActivityResponse> create(@Valid @RequestBody EconomicActivityRequest request,
                                                           Principal principal) {
        String username = principal != null ? principal.getName() : null;
        EconomicActivityResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/economic-activities/" + created.id())).body(created);
    }

    @PutMapping("/economic-activities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public EconomicActivityResponse update(@PathVariable Long id, @Valid @RequestBody EconomicActivityRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/economic-activities/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}