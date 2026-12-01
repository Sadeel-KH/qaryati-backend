
package com.qaryati.village.infra;

import java.io.Serializable;
import java.util.Objects;

public class VillageSourceId implements Serializable {

    private Long villageId;
    private Long sourceId;
    private String informationType;

    public VillageSourceId() {
    }

    public VillageSourceId(
            Long villageId,
            Long sourceId,
            String informationType
    ) {
        this.villageId = villageId;
        this.sourceId = sourceId;
        this.informationType = informationType;
    }

    public Long getVillageId() {
        return villageId;
    }

    public void setVillageId(Long villageId) {
        this.villageId = villageId;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public String getInformationType() {
        return informationType;
    }

    public void setInformationType(String informationType) {
        this.informationType = informationType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VillageSourceId that)) return false;
        return Objects.equals(villageId, that.villageId)
                && Objects.equals(sourceId, that.sourceId)
                && Objects.equals(informationType, that.informationType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(villageId, sourceId, informationType);
    }
}
