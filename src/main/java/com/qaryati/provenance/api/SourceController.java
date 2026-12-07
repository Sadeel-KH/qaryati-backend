package com.qaryati.provenance.api;

import com.qaryati.provenance.application.SourceService;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.domain.SourceType;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

@RestController
@RequestMapping("/api/v1/sources")
public class SourceController {

    private final SourceService sourceService;

    public SourceController(SourceService sourceService) {
        this.sourceService = sourceService;
    }

    @Operation(summary = "List sources",
            description = "Returns all registered sources (publications, official websites, "
                    + "censuses and other references) that data can be linked to.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sources retrieved successfully")
    })
    @GetMapping
    public ResponseEntity<List<SourceResponse>> getAll() {

        List<SourceResponse> sources =
                sourceService.getAll()
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(sources);
    }

    @Operation(summary = "Get a source",
            description = "Returns a single source by its id.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Source retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Source not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<SourceResponse> getById(
            @PathVariable Long id) {

        Source source = sourceService.getById(id);

        return ResponseEntity.ok(toResponse(source));
    }

    @Operation(summary = "Create a source",
            description = "Registers a new source. The title is required. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Source created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid source data")
    })
    @PreAuthorize("hasAuthority('SOURCE_CREATE')")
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

    @Operation(summary = "Update a source",
            description = "Replaces the details of an existing source. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Source updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid source data"),
            @ApiResponse(responseCode = "404", description = "Source not found")
    })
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

    @Operation(summary = "Delete a source",
            description = "Deletes a source. The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Source deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Source not found")
    })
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
}