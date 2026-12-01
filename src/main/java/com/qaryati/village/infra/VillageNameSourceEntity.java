
package com.qaryati.village.infra;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "village_name_sources")
@IdClass(VillageNameSourceId.class)
public class VillageNameSourceEntity {

    @Id
    @Column(name = "village_name_id")
    private Long villageNameId;

    @Id
    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linkedAt;

    public VillageNameSourceEntity() {}

    public VillageNameSourceEntity(Long villageNameId, Long sourceId) {
        this.villageNameId = villageNameId;
        this.sourceId = sourceId;
        this.linkedAt = LocalDateTime.now();
    }

    @PrePersist
    void onCreate() {
        if (linkedAt == null) {
            linkedAt = LocalDateTime.now();
        }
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

    public LocalDateTime getLinkedAt() {
        return linkedAt;
    }

    public void setLinkedAt(LocalDateTime linkedAt) {
        this.linkedAt = linkedAt;
    }
}
