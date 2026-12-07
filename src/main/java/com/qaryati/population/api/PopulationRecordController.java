package com.qaryati.population.api;

import com.qaryati.population.application.PopulationRecordService;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.security.application.AuthenticatedUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/population-records")
public class PopulationRecordController {

    private final PopulationRecordService populationRecordService;

    public PopulationRecordController(
            PopulationRecordService populationRecordService) {
        this.populationRecordService = populationRecordService;
    }

    // Create a new population record
    @PostMapping
    @PreAuthorize("hasAuthority('POPULATION_CREATE')")
    public ResponseEntity<PopulationRecordResponse> create(
            @Valid @RequestBody CreatePopulationRecordRequest request) {

        PopulationRecord record = new PopulationRecord(
                null,
                request.villageId(),
                request.population(),
                request.referenceYear(),
                request.referenceDate(),
                PopulationStatus.DRAFT,
                request.notes()
        );

        PopulationRecord saved = populationRecordService.create(record);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    // Update an existing population record
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('POPULATION_UPDATE')")
    public ResponseEntity<PopulationRecordResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePopulationRecordRequest request) {

        PopulationRecord updatedRecord = new PopulationRecord(
                null,
                request.villageId(),
                request.population(),
                request.referenceYear(),
                request.referenceDate(),
                PopulationStatus.DRAFT,
                request.notes()
        );

        PopulationRecord saved =
                populationRecordService.update(id, updatedRecord);

        return ResponseEntity.ok(toResponse(saved));
    }

    // Verify a DRAFT population record (requires POPULATION_VERIFY)
    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('POPULATION_VERIFY')")
    public ResponseEntity<PopulationRecordResponse> verify(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        PopulationRecord verified = populationRecordService.verify(id, user.id());
        return ResponseEntity.ok(toResponse(verified));
    }

    // Reject a DRAFT population record (requires POPULATION_VERIFY)
    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('POPULATION_VERIFY')")
    public ResponseEntity<PopulationRecordResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectPopulationRecordRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        PopulationRecord rejected =
                populationRecordService.reject(id, request.rejectionReason(), user.id());
        return ResponseEntity.ok(toResponse(rejected));
    }

    // Get a population record by ID (public read)
    @GetMapping("/{id}")
    public ResponseEntity<PopulationRecordResponse> getById(
            @PathVariable Long id) {

        PopulationRecord record = populationRecordService.getById(id);

        return ResponseEntity.ok(toResponse(record));
    }

    @GetMapping("/village/{villageId}")
public ResponseEntity<PopulationPageResponse> getByVillageId(
        @PathVariable Long villageId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {

    if (page < 0) {
        throw new IllegalArgumentException("page must be >= 0");
    }

    if (size < 1 || size > 100) {
        throw new IllegalArgumentException(
                "size must be between 1 and 100");
    }

    Page<PopulationRecordResponse> result =
            populationRecordService
                    .getByVillageId(
                            villageId,
                            PageRequest.of(page, size))
                    .map(this::toResponse);

    return ResponseEntity.ok(new PopulationPageResponse(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages()
    ));
}

    // Convert Domain object to API response
    private PopulationRecordResponse toResponse(PopulationRecord record) {
        return new PopulationRecordResponse(
                record.getId(),
                record.getVillageId(),
                record.getPopulation(),
                record.getReferenceYear(),
                record.getReferenceDate(),
                record.getStatus(),
                record.getNotes(),
                record.getRejectionReason(),
                record.getReviewedBy(),
                record.getReviewedAt()
        );
    }

    // Request used when creating a population record
    public record CreatePopulationRecordRequest(
            @NotNull Long villageId,
            @NotNull @PositiveOrZero Long population,
            @NotNull @Min(1800) @Max(2100) Integer referenceYear,
            LocalDate referenceDate,
            String notes
    ) {}

    // Request used when updating a population record
    public record UpdatePopulationRecordRequest(
            @NotNull Long villageId,
            @NotNull @PositiveOrZero Long population,
            @NotNull @Min(1800) @Max(2100) Integer referenceYear,
            LocalDate referenceDate,
            String notes
    ) {}

    public record RejectPopulationRecordRequest(
            @NotBlank String rejectionReason
    ) {}

    // Response returned by the API
    public record PopulationRecordResponse(
            Long id,
            Long villageId,
            Long population,
            Integer referenceYear,
            LocalDate referenceDate,
            PopulationStatus status,
            String notes,
            String rejectionReason,
            Long reviewedBy,
            LocalDateTime reviewedAt) {}
            public record PopulationPageResponse(
        List<PopulationRecordResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
}