package com.qaryati.population.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a historical population record for a village.
 * Business rules (population >= 0, year range) live here in the domain.
 */
public class PopulationRecord {

    public static final int MIN_YEAR = 1800;
    public static final int MAX_YEAR = 2100;

    private Long id;
    private Long villageId;
    private Long population;
    private Integer referenceYear;
    private LocalDate referenceDate;
    private PopulationStatus status;
    private String notes;
    private String rejectionReason;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;

    public PopulationRecord() {
        this.status = PopulationStatus.DRAFT;
    }

    public PopulationRecord(
            Long id,
            Long villageId,
            Long population,
            Integer referenceYear,
            LocalDate referenceDate,
            PopulationStatus status,
            String notes
    ) {
        this(id, villageId, population, referenceYear, referenceDate, status, notes,
                null, null, null);
    }

    public PopulationRecord(
            Long id,
            Long villageId,
            Long population,
            Integer referenceYear,
            LocalDate referenceDate,
            PopulationStatus status,
            String notes,
            String rejectionReason,
            Long reviewedBy,
            LocalDateTime reviewedAt
    ) {
        this.id = id;
        validateVillageId(villageId);
        validatePopulation(population);
        validateReferenceYear(referenceYear);
        if (status == null) {
            throw new IllegalArgumentException("Status is required");
        }
        this.villageId = villageId;
        this.population = population;
        this.referenceYear = referenceYear;
        this.referenceDate = referenceDate;
        this.status = status;
        this.notes = notes;
        this.rejectionReason = rejectionReason;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt;
        validateReviewMetadata();
    }

    public Long getId() { return id; }
    public Long getVillageId() { return villageId; }
    public Long getPopulation() { return population; }
    public Integer getReferenceYear() { return referenceYear; }
    public LocalDate getReferenceDate() { return referenceDate; }
    public PopulationStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public String getRejectionReason() { return rejectionReason; }
    public Long getReviewedBy() { return reviewedBy; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }

    public void setId(Long id) {
        this.id = id;
    }

    public void setVillageId(Long villageId) {
        ensureDraft();
        validateVillageId(villageId);
        if (this.villageId != null && !this.villageId.equals(villageId)) {
            throw new IllegalArgumentException(
                    "A population record cannot be moved to another village");
        }
        this.villageId = villageId;
    }

    public void setPopulation(Long population) {
        ensureDraft();
        validatePopulation(population);
        this.population = population;
    }

    public void setReferenceYear(Integer referenceYear) {
        ensureDraft();
        validateReferenceYear(referenceYear);
        this.referenceYear = referenceYear;
    }

    public void setReferenceDate(LocalDate referenceDate) {
        ensureDraft();
        this.referenceDate = referenceDate;
    }

    public void setNotes(String notes) {
        ensureDraft();
        this.notes = notes;
    }

    public void updateDraft(
            Long villageId,
            Long population,
            Integer referenceYear,
            LocalDate referenceDate,
            String notes
    ) {
        ensureDraft();
        if (!this.villageId.equals(villageId)) {
            throw new IllegalArgumentException(
                    "A population record cannot be moved to another village");
        }
        validatePopulation(population);
        validateReferenceYear(referenceYear);
        this.population = population;
        this.referenceYear = referenceYear;
        this.referenceDate = referenceDate;
        this.notes = notes;
    }

    public void verify(Long reviewerId, LocalDateTime reviewedAt) {
        ensureDraft();
        validateReviewer(reviewerId, reviewedAt);
        this.status = PopulationStatus.VERIFIED;
        this.reviewedBy = reviewerId;
        this.reviewedAt = reviewedAt;
    }

    public void reject(String reason, Long reviewerId, LocalDateTime reviewedAt) {
        ensureDraft();
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }
        validateReviewer(reviewerId, reviewedAt);
        this.status = PopulationStatus.REJECTED;
        this.rejectionReason = reason.trim();
        this.reviewedBy = reviewerId;
        this.reviewedAt = reviewedAt;
    }

    public void ensureUnreviewedDraft() {
        if (status != PopulationStatus.DRAFT || rejectionReason != null
                || reviewedBy != null || reviewedAt != null) {
            throw new IllegalArgumentException(
                    "Population record must be an unreviewed DRAFT");
        }
    }

    private void ensureDraft() {
        if (status != PopulationStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only DRAFT population records can be changed or reviewed");
        }
    }

    private static void validateVillageId(Long villageId) {
        if (villageId == null || villageId <= 0) {
            throw new IllegalArgumentException("Village id must be positive");
        }
    }

    private static void validatePopulation(Long population) {
        if (population == null || population < 0) {
            throw new IllegalArgumentException("Population must be zero or greater");
        }
    }

    private static void validateReferenceYear(Integer referenceYear) {
        if (referenceYear == null || referenceYear < MIN_YEAR || referenceYear > MAX_YEAR) {
            throw new IllegalArgumentException(
                    "Reference year must be between " + MIN_YEAR + " and " + MAX_YEAR);
        }
    }

    private static void validateReviewer(Long reviewerId, LocalDateTime reviewedAt) {
        if (reviewerId == null || reviewerId <= 0) {
            throw new IllegalArgumentException("Reviewer id must be positive");
        }
        if (reviewedAt == null) {
            throw new IllegalArgumentException("Review timestamp is required");
        }
    }

    private void validateReviewMetadata() {
        if (status == PopulationStatus.DRAFT) {
            if (rejectionReason != null || reviewedBy != null || reviewedAt != null) {
                throw new IllegalArgumentException(
                        "A DRAFT record cannot have review metadata");
            }
            return;
        }

        if (reviewedBy == null || reviewedBy <= 0 || reviewedAt == null) {
            throw new IllegalArgumentException(
                    "A reviewed record must have a reviewer and review timestamp");
        }
        if (status == PopulationStatus.VERIFIED && rejectionReason != null) {
            throw new IllegalArgumentException(
                    "A VERIFIED record cannot have a rejection reason");
        }
        if (status == PopulationStatus.REJECTED
                && (rejectionReason == null || rejectionReason.isBlank())) {
            throw new IllegalArgumentException(
                    "A REJECTED record must have a rejection reason");
        }
    }
}