package com.qaryati.provenance.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.domain.SourceType;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SourceServiceTest {

    @Mock
    private SourceRepository sources;

    @Mock
    private AuditService auditService;

    @Mock
    private AuditActorProvider auditActorProvider;

    private SourceService service;

    @BeforeEach
    void setUp() {
        service = new SourceService(sources, auditService, auditActorProvider);
    }

    @Test
    void createMapsSourceAndReturnsSavedRecord() {
        when(sources.save(any(SourceEntity.class))).thenAnswer(invocation -> {
            SourceEntity entity = invocation.getArgument(0);
            entity.setId(12L);
            entity.setCreatedAt(LocalDateTime.now());
            entity.setUpdatedAt(entity.getCreatedAt());
            return entity;
        });

        Source saved = service.create(source(null));

        assertThat(saved.getId()).isEqualTo(12L);
        assertThat(saved.getSourceType()).isEqualTo(SourceType.REPORT);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void create_takesCreatorFromAuthenticatedUserAndWritesAudit() {
        when(auditActorProvider.currentActorId()).thenReturn(Optional.of(5L));
        when(sources.save(any(SourceEntity.class))).thenAnswer(invocation -> {
            SourceEntity entity = invocation.getArgument(0);
            entity.setId(12L);
            entity.setCreatedAt(LocalDateTime.now());
            entity.setUpdatedAt(entity.getCreatedAt());
            return entity;
        });

        Source saved = service.create(source(null));

        assertThat(saved.getCreatedBy()).isEqualTo(5L);

        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);
        verify(auditService).record(
                eq(AuditEntityType.SOURCE),
                eq(12L),
                eq(AuditAction.CREATE),
                isNull(),
                isNull(),
                after.capture());
        assertThat(after.getValue().get("title").asText())
                .isEqualTo("Population report");
    }

    @Test
    void getById_mapsPersistedFieldsAndTimestamps() {
        SourceEntity entity = entity(12L);
        when(sources.findById(12L)).thenReturn(Optional.of(entity));

        Source result = service.getById(12L);

        assertThat(result.getTitle()).isEqualTo("Population report");
        assertThat(result.getSourceType()).isEqualTo(SourceType.REPORT);
        assertThat(result.getCreatedAt()).isEqualTo(entity.getCreatedAt());
        assertThat(result.getUpdatedAt()).isEqualTo(entity.getUpdatedAt());
    }

    @Test
    void getById_missingSource_throwsNotFound() {
        when(sources.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAll_mapsEverySource() {
        when(sources.findAll()).thenReturn(List.of(entity(12L), entity(13L)));

        assertThat(service.getAll())
                .extracting(Source::getId)
                .containsExactly(12L, 13L);
    }

    @Test
    void updateChangesEditableFieldsButPreservesCreator() {
        SourceEntity existing = entity(12L);
        existing.setCreatedBy(7L);
        when(sources.findById(12L)).thenReturn(Optional.of(existing));
        when(sources.save(existing)).thenReturn(existing);

        Source updatedInput = new Source(
                12L, "Updated report", "Statistics office", SourceType.CENSUS,
                "https://example.test/report", LocalDate.of(2025, 1, 1),
                "Updated description", null);

        Source updated = service.update(12L, updatedInput);

        assertThat(updated.getTitle()).isEqualTo("Updated report");
        assertThat(updated.getSourceType()).isEqualTo(SourceType.CENSUS);
        assertThat(updated.getCreatedBy()).isEqualTo(7L);
        verify(sources).save(existing);
    }

    @Test
    void update_writesAuditWithBeforeAndAfter() {
        SourceEntity existing = entity(12L);
        when(sources.findById(12L)).thenReturn(Optional.of(existing));
        when(sources.save(existing)).thenReturn(existing);

        Source updatedInput = new Source(
                12L, "Updated report", "Statistics office", SourceType.CENSUS,
                "https://example.test/report", LocalDate.of(2025, 1, 1),
                "Updated description", null);

        service.update(12L, updatedInput);

        ArgumentCaptor<JsonNode> before = ArgumentCaptor.forClass(JsonNode.class);
        ArgumentCaptor<JsonNode> after = ArgumentCaptor.forClass(JsonNode.class);
        verify(auditService).record(
                eq(AuditEntityType.SOURCE),
                eq(12L),
                eq(AuditAction.UPDATE),
                isNull(),
                before.capture(),
                after.capture());
        assertThat(before.getValue().get("title").asText())
                .isEqualTo("Population report");
        assertThat(after.getValue().get("title").asText())
                .isEqualTo("Updated report");
    }

    @Test
    void update_missingSource_throwsNotFound() {
        when(sources.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, source(null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(auditService);
    }

    @Test
    void delete_missingSource_throwsNotFound() {
        when(sources.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(auditService);
    }

    @Test
    void delete_existingSource_requestsDatabaseDeleteAndWritesAudit() {
        SourceEntity existing = entity(12L);
        when(sources.findById(12L)).thenReturn(Optional.of(existing));

        service.delete(12L);

        verify(sources).delete(existing);

        ArgumentCaptor<JsonNode> before = ArgumentCaptor.forClass(JsonNode.class);
        verify(auditService).record(
                eq(AuditEntityType.SOURCE),
                eq(12L),
                eq(AuditAction.DELETE),
                isNull(),
                before.capture(),
                isNull());
        assertThat(before.getValue().get("title").asText())
                .isEqualTo("Population report");
    }

    @Test
    void create_ignoresProvidedIdAndCreatesNewSource() {
        when(sources.save(any(SourceEntity.class))).thenAnswer(invocation -> {
            SourceEntity entity = invocation.getArgument(0);

            assertThat(entity.getId()).isNull();

            entity.setId(20L);
            entity.setCreatedAt(LocalDateTime.now());
            entity.setUpdatedAt(entity.getCreatedAt());

            return entity;
        });

        Source input = source(99L);

        Source saved = service.create(input);

        assertThat(saved.getId()).isEqualTo(20L);
    }

    @Test
    void getAll_returnsEmptyListWhenNoSourcesExist() {
        when(sources.findAll()).thenReturn(List.of());

        assertThat(service.getAll()).isEmpty();
    }

    private static Source source(Long id) {
        return new Source(
                id, "Population report", "Statistics office", SourceType.REPORT,
                "https://example.test/report", LocalDate.of(2024, 1, 1),
                "Annual report", null);
    }

    private static SourceEntity entity(Long id) {
        SourceEntity entity = new SourceEntity();
        entity.setId(id);
        entity.setTitle("Population report");
        entity.setOrganization("Statistics office");
        entity.setSourceType(SourceType.REPORT.name());
        entity.setUrl("https://example.test/report");
        entity.setPublicationDate(LocalDate.of(2024, 1, 1));
        entity.setDescription("Annual report");
        entity.setCreatedAt(LocalDateTime.of(2024, 1, 2, 10, 0));
        entity.setUpdatedAt(LocalDateTime.of(2024, 1, 3, 10, 0));
        return entity;
    }
}