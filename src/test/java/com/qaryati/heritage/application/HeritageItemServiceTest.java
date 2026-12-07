package com.qaryati.heritage.application;

import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.api.HeritageItemResponse;
import com.qaryati.heritage.domain.HeritageCategory;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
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
class HeritageItemServiceTest {

    @Mock
    private HeritageItemRepository repository;
    @Mock
   private AuditService auditService;

    @InjectMocks
    private HeritageItemService service;

    private HeritageItemRequest sampleRequest() {
        return new HeritageItemRequest(1L, HeritageCategory.FOOD, "المسخن", "أكلة تقليدية", 5L);
    }

    private HeritageItem sampleEntity(Long id) {
        HeritageItem h = new HeritageItem();
        h.setId(id);
        h.setVillageId(1L);
        h.setCategory(HeritageCategory.FOOD);
        h.setName("المسخن");
        h.setDescription("أكلة تقليدية");
        h.setSourceId(5L);
        return h;
    }

    @Test
    void create_savesEntityAndSetsCreatedBy() {
        when(repository.save(any(HeritageItem.class))).thenAnswer(inv -> inv.getArgument(0));

        HeritageItemResponse response = service.create(sampleRequest(), "sadeel");

        ArgumentCaptor<HeritageItem> captor = ArgumentCaptor.forClass(HeritageItem.class);
        verify(repository).save(captor.capture());
        HeritageItem saved = captor.getValue();

        assertThat(saved.getCreatedBy()).isEqualTo("sadeel");
        assertThat(saved.getCategory()).isEqualTo(HeritageCategory.FOOD);
        assertThat(saved.getName()).isEqualTo("المسخن");
        assertThat(saved.isDeleted()).isFalse();

        assertThat(response.name()).isEqualTo("المسخن");
        assertThat(response.category()).isEqualTo(HeritageCategory.FOOD);
    }

    @Test
    void get_existing_returnsResponse() {
        when(repository.findById(10L)).thenReturn(Optional.of(sampleEntity(10L)));

        HeritageItemResponse response = service.get(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("المسخن");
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
        HeritageItem deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void update_changesFieldsAndSaves() {
        HeritageItem existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(HeritageItem.class))).thenAnswer(inv -> inv.getArgument(0));

        HeritageItemRequest updateRequest =
                new HeritageItemRequest(1L, HeritageCategory.CRAFT, "التطريز", "تطريز يدوي", null);

        HeritageItemResponse response = service.update(10L, updateRequest);

        assertThat(response.name()).isEqualTo("التطريز");
        assertThat(response.category()).isEqualTo(HeritageCategory.CRAFT);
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
    HeritageItem existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HeritageItem.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    assertThat(existing.isDeleted()).isTrue();
    verify(repository).save(existing);
    verify(repository, never()).delete(any(HeritageItem.class));

    verify(auditService).record(
            eq(AuditEntityType.HERITAGE_ITEM),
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
        Page<HeritageItem> page =
                new PageImpl<>(List.of(sampleEntity(1L), sampleEntity(2L)), pageable, 2);
        when(repository.findByVillageIdAndDeletedFalse(1L, pageable)).thenReturn(page);

        Page<HeritageItemResponse> result = service.listByVillage(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(HeritageItemResponse::id).containsExactly(1L, 2L);
    }

@Test
void create_recordsAuditEntry() {
    when(repository.save(any(HeritageItem.class)))
            .thenAnswer(inv -> {
                HeritageItem item = inv.getArgument(0);
                item.setId(10L);
                return item;
            });

    service.create(sampleRequest(), "sadeel");

    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.HERITAGE_ITEM),
            eq(10L),
            eq(AuditAction.CREATE),
            isNull(),
            isNull(),
            afterCaptor.capture()
    );

    JsonNode after = afterCaptor.getValue();

    assertThat(after.get("category").asText())
            .isEqualTo("FOOD");
    assertThat(after.get("sourceId").asLong())
            .isEqualTo(5L);
    assertThat(after.get("deleted").asBoolean())
            .isFalse();
}

@Test
void update_recordsOnlyChangedFields() {
    HeritageItem existing = sampleEntity(10L);
    String originalName = existing.getName();

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HeritageItem.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    HeritageItemRequest request = new HeritageItemRequest(
            existing.getVillageId(),
            existing.getCategory(),
            "Updated Heritage Name",
            existing.getDescription(),
            existing.getSourceId()
    );

    service.update(10L, request);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.HERITAGE_ITEM),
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
    assertThat(before.get("name").asText()).isEqualTo(originalName);
    assertThat(after.get("name").asText())
            .isEqualTo("Updated Heritage Name");
}

@Test
void update_withoutChanges_doesNotRecordAudit() {
    HeritageItem existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HeritageItem.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.update(10L, sampleRequest());

    verify(auditService, never()).record(
            any(), any(), any(), any(), any(), any()
    );
}

@Test
void delete_recordsBeforeAndAfterSnapshots() {
    HeritageItem existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(HeritageItem.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.HERITAGE_ITEM),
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