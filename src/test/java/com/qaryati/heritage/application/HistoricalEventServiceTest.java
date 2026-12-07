package com.qaryati.heritage.application;

import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.api.HistoricalEventResponse;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.fasterxml.jackson.databind.JsonNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoricalEventServiceTest {

    @Mock
    private HistoricalEventRepository repository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private HistoricalEventService service;

    private HistoricalEventRequest sampleRequest() {
        return new HistoricalEventRequest(1L, "تأسيس القرية", "تأسست القرية قديماً", 1850, 5L);
    }

    private HistoricalEvent sampleEntity(Long id) {
        HistoricalEvent e = new HistoricalEvent();
        e.setId(id);
        e.setVillageId(1L);
        e.setTitle("تأسيس القرية");
        e.setDescription("تأسست القرية قديماً");
        e.setEventYear(1850);
        e.setSourceId(5L);
        return e;
    }

    @Test
    void create_savesEntityAndSetsCreatedBy() {
        when(repository.save(any(HistoricalEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        HistoricalEventResponse response = service.create(sampleRequest(), "sadeel");

        ArgumentCaptor<HistoricalEvent> captor = ArgumentCaptor.forClass(HistoricalEvent.class);
        verify(repository).save(captor.capture());
        HistoricalEvent saved = captor.getValue();

        assertThat(saved.getCreatedBy()).isEqualTo("sadeel");
        assertThat(saved.getTitle()).isEqualTo("تأسيس القرية");
        assertThat(saved.getEventYear()).isEqualTo(1850);
        assertThat(saved.getSourceId()).isEqualTo(5L);
        assertThat(saved.isDeleted()).isFalse();

        assertThat(response.title()).isEqualTo("تأسيس القرية");
        assertThat(response.sourceId()).isEqualTo(5L);
    }

    @Test
    void get_existing_returnsResponse() {
        when(repository.findById(10L)).thenReturn(Optional.of(sampleEntity(10L)));

        HistoricalEventResponse response = service.get(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("تأسيس القرية");
        assertThat(response.eventYear()).isEqualTo(1850);
    }

    @Test
    void get_notFound_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("99");
    }

    @Test
    void get_softDeleted_throws() {
        HistoricalEvent deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void update_changesFieldsAndSaves() {
        HistoricalEvent existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(HistoricalEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        HistoricalEventRequest updateRequest =
                new HistoricalEventRequest(1L, "بناء المدرسة", "أول مدرسة بالقرية", null, 7L);

        HistoricalEventResponse response = service.update(10L, updateRequest);

        assertThat(response.title()).isEqualTo("بناء المدرسة");
        assertThat(response.eventYear()).isNull();
        assertThat(response.sourceId()).isEqualTo(7L);
        verify(repository).save(existing);
    }

    @Test
    void update_notFound_throwsAndDoesNotSave() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, sampleRequest()))
                .isInstanceOf(NoSuchElementException.class);

        verify(repository, never()).save(any());
    }

   @Test
void delete_setsDeletedFlagInsteadOfRemoving() {
    HistoricalEvent existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HistoricalEvent.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    assertThat(existing.isDeleted()).isTrue();
    verify(repository).save(existing);
    verify(repository, never()).delete(any(HistoricalEvent.class));

    verify(auditService).record(
            eq(AuditEntityType.HISTORICAL_EVENT),
            eq(10L),
            eq(AuditAction.DELETE),
            isNull(),
            any(JsonNode.class),
            any(JsonNode.class)
    );
}

    @Test
    void delete_notFound_throwsAndDoesNotSave() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(NoSuchElementException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void listByVillage_returnsMappedPage() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<HistoricalEvent> page =
                new PageImpl<>(List.of(sampleEntity(1L), sampleEntity(2L)), pageable, 2);
        when(repository.findByVillageIdAndDeletedFalse(1L, pageable)).thenReturn(page);

        Page<HistoricalEventResponse> result = service.listByVillage(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(HistoricalEventResponse::id).containsExactly(1L, 2L);
    }

@Test
void create_recordsAuditEntry() {
    when(repository.save(any(HistoricalEvent.class)))
            .thenAnswer(inv -> {
                HistoricalEvent event = inv.getArgument(0);
                event.setId(10L);
                return event;
            });

    service.create(sampleRequest(), "sadeel");

    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.HISTORICAL_EVENT),
            eq(10L),
            eq(AuditAction.CREATE),
            isNull(),
            isNull(),
            afterCaptor.capture()
    );

    assertThat(afterCaptor.getValue().get("eventYear").asInt())
            .isEqualTo(1850);
    assertThat(afterCaptor.getValue().get("sourceId").asLong())
            .isEqualTo(5L);
}

@Test
void update_recordsOnlyChangedFields() {
    HistoricalEvent existing = sampleEntity(10L);
    String originalTitle = existing.getTitle();

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HistoricalEvent.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    HistoricalEventRequest request = new HistoricalEventRequest(
            existing.getVillageId(),
            "Updated Historical Event",
            existing.getDescription(),
            existing.getEventYear(),
            existing.getSourceId()
    );

    service.update(10L, request);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.HISTORICAL_EVENT),
            eq(10L),
            eq(AuditAction.UPDATE),
            isNull(),
            beforeCaptor.capture(),
            afterCaptor.capture()
    );

    JsonNode before = beforeCaptor.getValue();
    JsonNode after = afterCaptor.getValue();

    assertThat(before.size()).isEqualTo(1);
    assertThat(after.size()).isEqualTo(1);

    assertThat(before.get("title").asText())
            .isEqualTo(originalTitle);

    assertThat(after.get("title").asText())
            .isEqualTo("Updated Historical Event");
}

@Test
void update_withoutChanges_doesNotRecordAudit() {
    HistoricalEvent existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HistoricalEvent.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.update(10L, sampleRequest());

    verify(auditService, never()).record(
            any(), any(), any(), any(), any(), any()
    );
}

@Test
void delete_recordsBeforeAndAfterSnapshots() {
    HistoricalEvent existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HistoricalEvent.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.HISTORICAL_EVENT),
            eq(10L),
            eq(AuditAction.DELETE),
            isNull(),
            beforeCaptor.capture(),
            afterCaptor.capture()
    );

    assertThat(beforeCaptor.getValue().get("deleted").asBoolean())
            .isFalse();

    assertThat(afterCaptor.getValue().get("deleted").asBoolean())
            .isTrue();
}

}