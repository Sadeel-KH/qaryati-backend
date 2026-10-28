package com.qaryati.population.domain;

import java.time.LocalDate;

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
        this.id = id;
        setVillageId(villageId);
        setPopulation(population);
        setReferenceYear(referenceYear);
        this.referenceDate = referenceDate;
        setStatus(status);
        this.notes = notes;
    }

    public Long getId() { return id; }
    public Long getVillageId() { return villageId; }
    public Long getPopulation() { return population; }
    public Integer getReferenceYear() { return referenceYear; }
    public LocalDate getReferenceDate() { return referenceDate; }
    public PopulationStatus getStatus() { return status; }
    public String getNotes() { return notes; }

    public void setId(Long id) {
        this.id = id;
    }

    public void setVillageId(Long villageId) {
        if (villageId == null) {
            throw new IllegalArgumentException("Village id is required");
        }
        this.villageId = villageId;
    }

    public void setPopulation(Long population) {
        if (population == null || population < 0) {
            throw new IllegalArgumentException("Population must be zero or greater");
        }
        this.population = population;
    }

    public void setReferenceYear(Integer referenceYear) {
        if (referenceYear == null || referenceYear < MIN_YEAR || referenceYear > MAX_YEAR) {
            throw new IllegalArgumentException(
                    "Reference year must be between " + MIN_YEAR + " and " + MAX_YEAR);
        }
        this.referenceYear = referenceYear;
    }

    public void setReferenceDate(LocalDate referenceDate) {
        this.referenceDate = referenceDate;
    }

    public void setStatus(PopulationStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status is required");
        }
        this.status = status;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}