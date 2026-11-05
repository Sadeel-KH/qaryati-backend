package com.qaryati.population.infra;

import java.io.Serializable;
import java.util.Objects;

public class PopulationRecordSourceId implements Serializable {

    private Long populationRecordId;
    private Long sourceId;

    public PopulationRecordSourceId() {
    }

    public PopulationRecordSourceId(Long populationRecordId, Long sourceId) {
        this.populationRecordId = populationRecordId;
        this.sourceId = sourceId;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PopulationRecordSourceId that)) return false;

        return Objects.equals(populationRecordId, that.populationRecordId)
                && Objects.equals(sourceId, that.sourceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(populationRecordId, sourceId);
    }
}