package com.qaryati.heritage.api;

import com.qaryati.heritage.application.HeritageItemService;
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

    @GetMapping("/villages/{villageId}/heritage-items")
    public Page<HeritageItemResponse> listByVillage(@PathVariable Long villageId,
                                                    @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.listByVillage(villageId, pageable);
    }

    @GetMapping("/heritage-items/{id}")
    public HeritageItemResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/heritage-items")
    @PreAuthorize("hasAuthority('CONTENT_CREATE')")
    public ResponseEntity<HeritageItemResponse> create(@Valid @RequestBody HeritageItemRequest request,
                                                       Principal principal) {
        String username = principal != null ? principal.getName() : null;
        HeritageItemResponse created = service.create(request, username);
        return ResponseEntity.created(URI.create("/api/v1/heritage-items/" + created.id())).body(created);
    }

    @PutMapping("/heritage-items/{id}")
    @PreAuthorize("hasAuthority('CONTENT_UPDATE')")
    public HeritageItemResponse update(@PathVariable Long id, @Valid @RequestBody HeritageItemRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/heritage-items/{id}")
    @PreAuthorize("hasAuthority('CONTENT_DELETE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}