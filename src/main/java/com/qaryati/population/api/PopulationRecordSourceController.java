package com.qaryati.population.api;

import com.qaryati.population.application.PopulationRecordSourceService;
import com.qaryati.provenance.domain.Source;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/population-records/{populationRecordId}/sources")
public class PopulationRecordSourceController {

    private final PopulationRecordSourceService sourceService;

    public PopulationRecordSourceController(
            PopulationRecordSourceService sourceService) {
        this.sourceService = sourceService;
    }

    @Operation(summary = "Link a source to a population record",
            description = "Links an existing source to a population record. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Source linked successfully"),
            @ApiResponse(responseCode = "404", description = "Population record or source not found"),
            @ApiResponse(responseCode = "409", description = "Source is already linked to this population record")
    })
    @PreAuthorize("hasAuthority('POPULATION_CREATE')")
    @PostMapping("/{sourceId}")
    public ResponseEntity<Void> linkSource(
            @PathVariable Long populationRecordId,
            @PathVariable Long sourceId) {

        sourceService.linkSource(populationRecordId, sourceId);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(summary = "List sources of a population record",
            description = "Returns the sources linked to a population record.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sources retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Population record not found")
    })
    @GetMapping
    public ResponseEntity<List<SourceResponse>> getSources(
            @PathVariable Long populationRecordId) {

        List<SourceResponse> sources =
                sourceService.getSources(populationRecordId)
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(sources);
    }

    @Operation(summary = "Unlink a source from a population record",
            description = "Removes the link between a source and a population record. "
                    + "A verified record must keep at least one source, so its last source "
                    + "cannot be removed. The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Source unlinked successfully"),
            @ApiResponse(responseCode = "404", description = "Population record or source not found"),
            @ApiResponse(responseCode = "409", description = "Cannot remove the last source of a verified record")
    })
    @PreAuthorize("hasAuthority('POPULATION_UPDATE')")
    @DeleteMapping("/{sourceId}")
    public ResponseEntity<Void> unlinkSource(
            @PathVariable Long populationRecordId,
            @PathVariable Long sourceId) {

        sourceService.unlinkSource(populationRecordId, sourceId);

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

    public record SourceResponse(
            Long id,
            String title,
            String organization,
            com.qaryati.provenance.domain.SourceType sourceType,
            String url,
            LocalDate publicationDate,
            String description,
            Long createdBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
}