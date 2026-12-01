
package com.qaryati.village.infra;

import java.io.Serializable;
import java.util.Objects;

public class VillageNameSourceId implements Serializable {

    private Long villageNameId;
    private Long sourceId;

    public VillageNameSourceId() {}

    public VillageNameSourceId(Long villageNameId, Long sourceId) {
        this.villageNameId = villageNameId;
        this.sourceId = sourceId;
    }

    public Long getVillageNameId() {
        return villageNameId;
    }

    public void setVillageNameId(Long villageNameId) {
        this.villageNameId = villageNameId;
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
        if (!(o instanceof VillageNameSourceId that)) return false;
        return Objects.equals(villageNameId, that.villageNameId)
                && Objects.equals(sourceId, that.sourceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(villageNameId, sourceId);
    }
}
