
package com.qaryati.population.api;

import com.qaryati.population.application.PopulationRecordSourceService;
import com.qaryati.provenance.domain.Source;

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

    // Link a source to a population record
    @PreAuthorize("hasAuthority('POPULATION_CREATE')")
    @PostMapping("/{sourceId}")
    public ResponseEntity<Void> linkSource(
            @PathVariable Long populationRecordId,
            @PathVariable Long sourceId) {

        sourceService.linkSource(populationRecordId, sourceId);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // Get all sources linked to a population record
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

    // Remove a source link from a population record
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
