
package com.qaryati.population.api;

import com.qaryati.common.error.ReviewerIdentityUnavailableException;
import com.qaryati.population.application.PopulationRecordService;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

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
    // Verify a DRAFT population record (REVIEWER / ADMIN only, enforced in SecurityConfig)
    @PatchMapping("/{id}/verify")
    public ResponseEntity<PopulationRecordResponse> verify(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        PopulationRecord verified = populationRecordService.verify(id, reviewerId(jwt));
        return ResponseEntity.ok(toResponse(verified));
    }

    // Reject a DRAFT population record
    @PatchMapping("/{id}/reject")
    public ResponseEntity<PopulationRecordResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectPopulationRecordRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        PopulationRecord rejected =
                populationRecordService.reject(id, request.rejectionReason(), reviewerId(jwt));
        return ResponseEntity.ok(toResponse(rejected));
    }

    private static Long reviewerId(Jwt jwt) {
        if (jwt == null) {
            throw new ReviewerIdentityUnavailableException();
        }
        return Long.valueOf(jwt.getSubject());
    }

    // Get a population record by ID
    @GetMapping("/{id}")
    public ResponseEntity<PopulationRecordResponse> getById(
            @PathVariable Long id) {

        PopulationRecord record = populationRecordService.getById(id);

        return ResponseEntity.ok(toResponse(record));
    }

    // Get all population records for a village
    @GetMapping("/village/{villageId}")
    public ResponseEntity<List<PopulationRecordResponse>> getByVillageId(
            @PathVariable Long villageId) {

        List<PopulationRecordResponse> records =
                populationRecordService.getByVillageId(villageId)
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(records);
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
}
