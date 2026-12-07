
package com.qaryati.provenance.api;

import com.qaryati.provenance.application.SourceService;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.domain.SourceType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.qaryati.security.application.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@RestController
@RequestMapping("/api/v1/sources")
public class SourceController {

    private final SourceService sourceService;

    public SourceController(SourceService sourceService) {
        this.sourceService = sourceService;
    }

    // Get all sources
   @GetMapping
public ResponseEntity<SourcePageResponse> getAll(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {

    if (page < 0) {
        throw new IllegalArgumentException("page must be >= 0");
    }

    if (size < 1 || size > 100) {
        throw new IllegalArgumentException(
                "size must be between 1 and 100");
    }

    Page<SourceResponse> result = sourceService
            .getAll(PageRequest.of(page, size, Sort.by("id")))
            .map(this::toResponse);

    return ResponseEntity.ok(new SourcePageResponse(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages()
    ));
}

    // Get source by ID
    @GetMapping("/{id}")
    public ResponseEntity<SourceResponse> getById(
            @PathVariable Long id) {

        Source source = sourceService.getById(id);

        return ResponseEntity.ok(toResponse(source));
    }

   @PreAuthorize("hasAuthority('SOURCE_CREATE')")
@PostMapping
public ResponseEntity<SourceResponse> create(
        @Valid @RequestBody CreateSourceRequest request,
        @AuthenticationPrincipal AuthenticatedUser user) {

    Source source = new Source(
            null,
            request.title(),
            request.organization(),
            request.sourceType(),
            request.url(),
            request.publicationDate(),
            request.description(),
            user.id()
    );

    Source saved = sourceService.create(source);

    return ResponseEntity.status(HttpStatus.CREATED)
            .body(toResponse(saved));
}

    // Update source
    @PreAuthorize("hasAuthority('SOURCE_UPDATE')")

    @PutMapping("/{id}")
    public ResponseEntity<SourceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSourceRequest request) {

        Source source = new Source(
                id,
                request.title(),
                request.organization(),
                request.sourceType(),
                request.url(),
                request.publicationDate(),
                request.description(),
                null
        );

        Source updated = sourceService.update(id, source);

        return ResponseEntity.ok(toResponse(updated));
    }

    // Delete source
    @PreAuthorize("hasAuthority('SOURCE_DELETE')")
    @DeleteMapping("/{id}")
    
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        sourceService.delete(id);

        return ResponseEntity.noContent().build();
    }

    private SourceResponse toResponse(Source source) {
        return new SourceResponse(
                source.getId(),
                source.getTitle(),
                source.getOrganization(),
                source.getSourceType(),
                source.getUrl(),
                source.getPublicationDate(),
                source.getDescription(),
                source.getCreatedBy(),
                source.getCreatedAt(),
                source.getUpdatedAt()
        );
    }

    // Request used when creating a source
    public record CreateSourceRequest(
            @NotBlank
            @Size(max = 255)
            String title,

            @Size(max = 200)
            String organization,

            SourceType sourceType,

            String url,

            LocalDate publicationDate,

            String description
    ) {}

    // Request used when updating a source
    public record UpdateSourceRequest(
            @NotBlank
            @Size(max = 255)
            String title,

            @Size(max = 200)
            String organization,

            SourceType sourceType,

            String url,

            LocalDate publicationDate,

            String description
    ) {}

    public record SourceResponse(
            Long id,
            String title,
            String organization,
            SourceType sourceType,
            String url,
            LocalDate publicationDate,
            String description,
            Long createdBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
    public record SourcePageResponse(
        List<SourceResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
}
