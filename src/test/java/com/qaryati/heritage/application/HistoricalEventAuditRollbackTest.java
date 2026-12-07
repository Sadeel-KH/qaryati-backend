
package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;

@DataJpaTest
@ActiveProfiles("test")
@Import(HistoricalEventService.class)
class HistoricalEventAuditRollbackTest {

    @Autowired
    private HistoricalEventService service;

    @Autowired
    private HistoricalEventRepository events;

    @Autowired
    private SourceRepository sources;

    @Autowired
    private VillageRepository villages;

    @Autowired
    private GovernorateRepository governorates;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private AuditService auditService;

    private Long createVillage() {
        Governorate governorate = new Governorate();
        governorate.setNameAr("جنين");
        governorate.setNameEn("Jenin");
        governorate = governorates.saveAndFlush(governorate);

        Village village = new Village();
        village.setNameAr("برقين");
        village.setNameEn("Burqin");
        village.setGovernorate(governorate);

        return villages.saveAndFlush(village).getId();
    }

    private Long createSource() {
        SourceEntity source = new SourceEntity();
        source.setTitle("Historical Events Test Source");

        return sources.saveAndFlush(source).getId();
    }

    private HistoricalEvent createEvent(
            Long villageId, Long sourceId) {

        HistoricalEvent event = new HistoricalEvent();
        event.setVillageId(villageId);
        event.setSourceId(sourceId);
        event.setTitle("Original Event");
        event.setDescription("Original description");
        event.setEventYear(1850);

        return events.saveAndFlush(event);
    }

    private HistoricalEventRequest request(
            Long villageId,
            Long sourceId,
            String title) {

        return new HistoricalEventRequest(
                villageId,
                title,
                "Updated description",
                1900,
                sourceId
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackHistoricalEventCreate() {
        Long villageId = createVillage();
        Long sourceId = createSource();
        long originalCount = events.count();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.HISTORICAL_EVENT),
                        anyLong(),
                        eq(AuditAction.CREATE),
                        isNull(),
                        isNull(),
                        any()
                );

        assertThatThrownBy(() -> service.create(
                request(villageId, sourceId, "New Event"),
                "editor"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        assertThat(events.count()).isEqualTo(originalCount);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackHistoricalEventUpdate() {
        Long villageId = createVillage();
        Long sourceId = createSource();

        HistoricalEvent saved = createEvent(villageId, sourceId);
        Long id = saved.getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.HISTORICAL_EVENT),
                        eq(id),
                        eq(AuditAction.UPDATE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(() -> service.update(
                id,
                request(villageId, sourceId, "Changed Event")
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        HistoricalEvent unchanged = events.findById(id)
                .orElseThrow();

        assertThat(unchanged.getTitle())
                .isEqualTo("Original Event");
        assertThat(unchanged.getEventYear())
                .isEqualTo(1850);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackHistoricalEventDelete() {
        Long villageId = createVillage();
        Long sourceId = createSource();

        HistoricalEvent saved = createEvent(villageId, sourceId);
        Long id = saved.getId();

        doThrow(new IllegalStateException("Audit persistence failed"))
                .when(auditService)
                .record(
                        eq(AuditEntityType.HISTORICAL_EVENT),
                        eq(id),
                        eq(AuditAction.DELETE),
                        isNull(),
                        any(),
                        any()
                );

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit persistence failed");

        entityManager.clear();

        HistoricalEvent unchanged = events.findById(id)
                .orElseThrow();

        assertThat(unchanged.isDeleted()).isFalse();
    }
}
