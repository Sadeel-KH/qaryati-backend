package com.qaryati.economy.application;

import com.qaryati.economy.api.EconomicActivityRequest;
import com.qaryati.economy.api.EconomicActivityResponse;
import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.domain.EconomicCategory;
import com.qaryati.economy.infra.EconomicActivityRepository;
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
class EconomicActivityServiceTest {

    @Mock
    private EconomicActivityRepository repository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private EconomicActivityService service;

    private EconomicActivityRequest sampleRequest() {
        return new EconomicActivityRequest(1L, EconomicCategory.CROP, "الزيتون", "زراعة الزيتون", 5L);
    }

    private EconomicActivity sampleEntity(Long id) {
        EconomicActivity a = new EconomicActivity();
        a.setId(id);
        a.setVillageId(1L);
        a.setCategory(EconomicCategory.CROP);
        a.setName("الزيتون");
        a.setDescription("زراعة الزيتون");
        a.setSourceId(5L);
        return a;
    }

    @Test
    void create_savesEntityAndSetsCreatedBy() {
        when(repository.save(any(EconomicActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        EconomicActivityResponse response = service.create(sampleRequest(), "sadeel");

        ArgumentCaptor<EconomicActivity> captor = ArgumentCaptor.forClass(EconomicActivity.class);
        verify(repository).save(captor.capture());
        EconomicActivity saved = captor.getValue();

        assertThat(saved.getCreatedBy()).isEqualTo("sadeel");
        assertThat(saved.getCategory()).isEqualTo(EconomicCategory.CROP);
        assertThat(saved.getName()).isEqualTo("الزيتون");
        assertThat(saved.isDeleted()).isFalse();

        assertThat(response.name()).isEqualTo("الزيتون");
        assertThat(response.category()).isEqualTo(EconomicCategory.CROP);
    }

    @Test
    void get_existing_returnsResponse() {
        when(repository.findById(10L)).thenReturn(Optional.of(sampleEntity(10L)));

        EconomicActivityResponse response = service.get(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("الزيتون");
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
        EconomicActivity deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void update_changesFieldsAndSaves() {
        EconomicActivity existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(EconomicActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        EconomicActivityRequest updateRequest =
                new EconomicActivityRequest(1L, EconomicCategory.INDUSTRY, "معصرة", "معصرة زيتون", null);

        EconomicActivityResponse response = service.update(10L, updateRequest);

        assertThat(response.name()).isEqualTo("معصرة");
        assertThat(response.category()).isEqualTo(EconomicCategory.INDUSTRY);
        assertThat(response.sourceId()).isNull();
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
    EconomicActivity existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(EconomicActivity.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    assertThat(existing.isDeleted()).isTrue();
    verify(repository).save(existing);
    verify(repository, never()).delete(any(EconomicActivity.class));

    verify(auditService).record(
            eq(AuditEntityType.ECONOMIC_ACTIVITY),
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
        Page<EconomicActivity> page =
                new PageImpl<>(List.of(sampleEntity(1L), sampleEntity(2L)), pageable, 2);
        when(repository.findByVillageIdAndDeletedFalse(1L, pageable)).thenReturn(page);

        Page<EconomicActivityResponse> result = service.listByVillage(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(EconomicActivityResponse::id).containsExactly(1L, 2L);
    }

@Test
void create_recordsAuditEntry() {
    when(repository.save(any(EconomicActivity.class)))
            .thenAnswer(inv -> {
                EconomicActivity activity = inv.getArgument(0);
                activity.setId(10L);
                return activity;
            });

    service.create(sampleRequest(), "sadeel");

    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.ECONOMIC_ACTIVITY),
            eq(10L),
            eq(AuditAction.CREATE),
            isNull(),
            isNull(),
            afterCaptor.capture()
    );

    JsonNode after = afterCaptor.getValue();

    assertThat(after.get("category").asText())
            .isEqualTo("CROP");
    assertThat(after.get("sourceId").asLong())
            .isEqualTo(5L);
    assertThat(after.get("deleted").asBoolean())
            .isFalse();
}

@Test
void update_recordsOnlyChangedFields() {
    EconomicActivity existing = sampleEntity(10L);
    String originalName = existing.getName();

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(EconomicActivity.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    EconomicActivityRequest request = new EconomicActivityRequest(
            existing.getVillageId(),
            existing.getCategory(),
            "Updated Economic Name",
            existing.getDescription(),
            existing.getSourceId()
    );

    service.update(10L, request);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.ECONOMIC_ACTIVITY),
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
    assertThat(before.get("name").asText())
            .isEqualTo(originalName);
    assertThat(after.get("name").asText())
            .isEqualTo("Updated Economic Name");
}

@Test
void update_withoutChanges_doesNotRecordAudit() {
    EconomicActivity existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(EconomicActivity.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.update(10L, sampleRequest());

    verify(auditService, never()).record(
            any(), any(), any(), any(), any(), any()
    );
}

@Test
void delete_recordsBeforeAndAfterSnapshots() {
    EconomicActivity existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(EconomicActivity.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.ECONOMIC_ACTIVITY),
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