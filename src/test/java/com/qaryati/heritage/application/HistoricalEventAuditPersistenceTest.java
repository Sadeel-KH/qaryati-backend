
package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogEntity;
import com.qaryati.audit.infra.AuditLogRepository;
import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceRepository;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.VillageRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import({
        HistoricalEventService.class,
        AuditService.class,
        AuditActorProvider.class
})
class HistoricalEventAuditPersistenceTest {

    @Autowired
    private HistoricalEventService service;

    @Autowired
    private HistoricalEventRepository events;

    @Autowired
    private AuditLogRepository auditLogs;

    @Autowired
    private SourceRepository sources;

    @Autowired
    private VillageRepository villages;

    @Autowired
    private GovernorateRepository governorates;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createUpdateDeletePersistCorrectAuditEntries() {
        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);
        village = villages.saveAndFlush(village);

        SourceEntity source = new SourceEntity();
        source.setTitle("Historical Events Test Source");
        source = sources.saveAndFlush(source);

        Long villageId = village.getId();
        Long sourceId = source.getId();

        // CREATE
        service.create(
                request(villageId, sourceId, "Original Event"),
                "editor"
        );

        HistoricalEvent saved = events.findAll().stream()
                .filter(e -> "Original Event".equals(e.getTitle()))
                .findFirst()
                .orElseThrow();

        Long eventId = saved.getId();

        // UPDATE
        service.update(
                eventId,
                request(villageId, sourceId, "Updated Event")
        );

        // DELETE
        service.delete(eventId);

        auditLogs.flush();
        events.flush();
        entityManager.clear();

        List<AuditLogEntity> entries = auditLogs.findAll()
                .stream()
                .filter(e -> e.getEntityType()
                        == AuditEntityType.HISTORICAL_EVENT)
                .filter(e -> eventId.equals(e.getEntityId()))
                .toList();

        assertThat(entries).hasSize(3);

        AuditLogEntity created = find(entries, AuditAction.CREATE);
        AuditLogEntity updated = find(entries, AuditAction.UPDATE);
        AuditLogEntity deleted = find(entries, AuditAction.DELETE);

        // CREATE
        assertThat(created.getBeforeValue()).isNull();
        assertThat(created.getAfterValue().get("title").asText())
                .isEqualTo("Original Event");

        assertThat(created.getAfterValue().get("sourceId").asLong())
                .isEqualTo(sourceId);

        // UPDATE
        assertThat(updated.getBeforeValue().get("title").asText())
                .isEqualTo("Original Event");

        assertThat(updated.getAfterValue().get("title").asText())
                .isEqualTo("Updated Event");

        assertThat(updated.getBeforeValue().size()).isEqualTo(1);
        assertThat(updated.getAfterValue().size()).isEqualTo(1);

        // DELETE
        assertThat(deleted.getBeforeValue().get("deleted").asBoolean())
                .isFalse();

        assertThat(deleted.getAfterValue().get("deleted").asBoolean())
                .isTrue();

        // METADATA
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.getId()).isNotNull();
            assertThat(entry.getChangedAt()).isNotNull();
            assertThat(entry.getChangedBy()).isNull();
        });

        // SOFT DELETE
        HistoricalEvent stored = events.findById(eventId)
                .orElseThrow();

        assertThat(stored.isDeleted()).isTrue();
    }

    private HistoricalEventRequest request(
            Long villageId,
            Long sourceId,
            String title) {

        return new HistoricalEventRequest(
                villageId,
                title,
                "Historical description",
                1850,
                sourceId
        );
    }

    private AuditLogEntity find(
            List<AuditLogEntity> entries,
            AuditAction action) {

        return entries.stream()
                .filter(e -> e.getAction() == action)
                .findFirst()
                .orElseThrow();
    }
}
