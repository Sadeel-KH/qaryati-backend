package com.qaryati.population.api;

import com.qaryati.population.application.PopulationRecordService;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.security.application.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

@RestController
@RequestMapping("/api/v1/population-records")
public class PopulationRecordController {

    private final PopulationRecordService populationRecordService;

    public PopulationRecordController(
            PopulationRecordService populationRecordService) {
        this.populationRecordService = populationRecordService;
    }

    @Operation(summary = "Create a population record",
            description = "Creates a population record for a village and reference year. "
                    + "New records always start in DRAFT status until they are verified.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Population record created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid population record data"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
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

    @Operation(summary = "Update a population record",
            description = "Replaces the details of an existing population record. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Population record updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid population record data"),
            @ApiResponse(responseCode = "404", description = "Population record not found")
    })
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

    @Operation(summary = "Verify a population record",
            description = "Marks a DRAFT population record as verified and records "
                    + "the reviewer and the review time.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Population record verified successfully"),
            @ApiResponse(responseCode = "404", description = "Population record not found"),
            @ApiResponse(responseCode = "409", description = "Population record cannot be verified in its current state")
    })
    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('POPULATION_VERIFY')")
    public ResponseEntity<PopulationRecordResponse> verify(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        PopulationRecord verified = populationRecordService.verify(id, user.id());
        return ResponseEntity.ok(toResponse(verified));
    }

    @Operation(summary = "Reject a population record",
            description = "Rejects a DRAFT population record. A rejection reason is required "
                    + "and is stored with the record together with the reviewer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Population record rejected successfully"),
            @ApiResponse(responseCode = "400", description = "Rejection reason is missing"),
            @ApiResponse(responseCode = "404", description = "Population record not found"),
            @ApiResponse(responseCode = "409", description = "Population record cannot be rejected in its current state")
    })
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

    @Operation(summary = "Get a population record",
            description = "Returns a single population record by its id. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Population record retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Population record not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<PopulationRecordResponse> getById(
            @PathVariable Long id) {

        PopulationRecord record = populationRecordService.getById(id);

        return ResponseEntity.ok(toResponse(record));
    }

    @Operation(summary = "List population records of a village",
            description = "Returns a page of the population records of a village, "
                    + "ordered by reference year by default. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Population records retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/village/{villageId}")
    public ResponseEntity<Page<PopulationRecordResponse>> getByVillageId(
            @PathVariable Long villageId,
            @PageableDefault(size = 20, sort = "referenceYear") Pageable pageable) {

        Page<PopulationRecordResponse> records =
                populationRecordService.getByVillageId(villageId, pageable)
                        .map(this::toResponse);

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