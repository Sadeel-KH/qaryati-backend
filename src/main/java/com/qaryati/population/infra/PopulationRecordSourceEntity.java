package com.qaryati.population.infra;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "population_record_sources")
@IdClass(PopulationRecordSourceId.class)
public class PopulationRecordSourceEntity {

    @Id
    @Column(name = "population_record_id")
    private Long populationRecordId;

    @Id
    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linkedAt;

    public PopulationRecordSourceEntity() {
    }

    public PopulationRecordSourceEntity(
            Long populationRecordId,
            Long sourceId
    ) {
        this.populationRecordId = populationRecordId;
        this.sourceId = sourceId;
        this.linkedAt = LocalDateTime.now();
    }

    public Long getPopulationRecordId() {
        return populationRecordId;
    }

    public void setPopulationRecordId(Long populationRecordId) {
        this.populationRecordId = populationRecordId;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public LocalDateTime getLinkedAt() {
        return linkedAt;
    }

    public void setLinkedAt(LocalDateTime linkedAt) {
        this.linkedAt = linkedAt;
    }
}