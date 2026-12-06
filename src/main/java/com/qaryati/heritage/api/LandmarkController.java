package com.qaryati.heritage.api;

import com.qaryati.heritage.application.LandmarkService;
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

    @GetMapping("/villages/{villageId}/landmarks")
    public Page<LandmarkResponse> listByVillage(@PathVariable Long villageId,
                                                @PageableDefault(size = 20, sort = "nameAr") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @GetMapping("/landmarks/{id}")
    public LandmarkResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/landmarks")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<LandmarkResponse> create(@Valid @RequestBody LandmarkRequest request,
                                                   Principal principal) {
        String username = principal != null ? principal.getName() : null;
        LandmarkResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/landmarks/" + created.id())).body(created);
    }

    @PutMapping("/landmarks/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public LandmarkResponse update(@PathVariable Long id, @Valid @RequestBody LandmarkRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/landmarks/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}