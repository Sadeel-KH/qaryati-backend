
package com.qaryati.village.infra;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "village_sources")
@IdClass(VillageSourceId.class)
public class VillageSourceEntity {

    @Id
    @Column(name = "village_id", nullable = false)
    private Long villageId;

    @Id
    @Column(name = "source_id", nullable = false)
    private Long sourceId;

    @Id
    @Column(name = "information_type", nullable = false, length = 30)
    private String informationType;

    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linkedAt;

    public VillageSourceEntity() {
    }

    public VillageSourceEntity(
            Long villageId,
            Long sourceId,
            String informationType
    ) {
        this.villageId = villageId;
        this.sourceId = sourceId;
        this.informationType = informationType;
        this.linkedAt = LocalDateTime.now();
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

    public LocalDateTime getLinkedAt() {
        return linkedAt;
    }

    public void setLinkedAt(LocalDateTime linkedAt) {
        this.linkedAt = linkedAt;
    }

    @PrePersist
    void onCreate() {
        if (linkedAt == null) {
            linkedAt = LocalDateTime.now();
        }
    }
}
