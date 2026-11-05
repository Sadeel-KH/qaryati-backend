
package com.qaryati.population.api;

import com.qaryati.population.application.SourceService;
import com.qaryati.population.domain.Source;
import com.qaryati.population.domain.SourceType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/sources")
public class SourceController {

    private final SourceService sourceService;

    public SourceController(SourceService sourceService) {
        this.sourceService = sourceService;
    }

    // Get all sources
    @GetMapping
    public ResponseEntity<List<SourceResponse>> getAll() {

        List<SourceResponse> sources =
                sourceService.getAll()
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(sources);
    }

    // Get source by ID
    @GetMapping("/{id}")
    public ResponseEntity<SourceResponse> getById(
            @PathVariable Long id) {

        Source source = sourceService.getById(id);

        return ResponseEntity.ok(toResponse(source));
    }

    // Create source
    @PostMapping
    public ResponseEntity<SourceResponse> create(
            @Valid @RequestBody CreateSourceRequest request) {

        Source source = new Source(
                null,
                request.title(),
                request.organization(),
                request.sourceType(),
                request.url(),
                request.publicationDate(),
                request.description(),
                null
        );

        Source saved = sourceService.create(source);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    // Update source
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
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        sourceService.delete(id);

        return ResponseEntity.noContent().build();
    }

    // Convert Domain object to API response
private SourceResponse toResponse(Source source) {
    return new SourceResponse(
            source.getId(),
            source.getTitle(),
            source.getOrganization(),
            source.getSourceType(),
            source.getUrl(),
            source.getPublicationDate(),
            source.getDescription(),
            source.getCreatedBy()
    );
}
    // Request used when creating a source
    public record CreateSourceRequest(
            @NotBlank
            @Size(max = 255)
            String title,

            @Size(max = 200)
            String organization,

            @NotNull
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

            @NotNull
            SourceType sourceType,

            String url,

            LocalDate publicationDate,

            String description
    ) {}

    // Response returned by the API


    public record SourceResponse(
        Long id,
        String title,
        String organization,
        SourceType sourceType,
        String url,
        LocalDate publicationDate,
        String description,
        Long createdBy
) {}
}
