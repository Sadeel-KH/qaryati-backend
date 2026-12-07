package com.qaryati.economy.application;

import com.qaryati.economy.api.FacilityRequest;
import com.qaryati.economy.api.FacilityResponse;
import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.domain.FacilityType;
import com.qaryati.economy.infra.FacilityRepository;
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
class FacilityServiceTest {

    @Mock
    private FacilityRepository repository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private FacilityService service;

    private FacilityRequest sampleRequest() {
        return new FacilityRequest(1L, FacilityType.SCHOOL, "مدرسة القرية", "مدرسة ابتدائية", 5L);
    }

    private Facility sampleEntity(Long id) {
        Facility f = new Facility();
        f.setId(id);
        f.setVillageId(1L);
        f.setFacilityType(FacilityType.SCHOOL);
        f.setName("مدرسة القرية");
        f.setDescription("مدرسة ابتدائية");
        f.setSourceId(5L);
        return f;
    }

    @Test
    void create_savesEntityAndSetsCreatedBy() {
        when(repository.save(any(Facility.class))).thenAnswer(inv -> inv.getArgument(0));

        FacilityResponse response = service.create(sampleRequest(), "sadeel");

        ArgumentCaptor<Facility> captor = ArgumentCaptor.forClass(Facility.class);
        verify(repository).save(captor.capture());
        Facility saved = captor.getValue();

        assertThat(saved.getCreatedBy()).isEqualTo("sadeel");
        assertThat(saved.getFacilityType()).isEqualTo(FacilityType.SCHOOL);
        assertThat(saved.getName()).isEqualTo("مدرسة القرية");
        assertThat(saved.isDeleted()).isFalse();

        assertThat(response.name()).isEqualTo("مدرسة القرية");
        assertThat(response.facilityType()).isEqualTo(FacilityType.SCHOOL);
    }

    @Test
    void get_existing_returnsResponse() {
        when(repository.findById(10L)).thenReturn(Optional.of(sampleEntity(10L)));

        FacilityResponse response = service.get(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("مدرسة القرية");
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
        Facility deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void update_changesFieldsAndSaves() {
        Facility existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Facility.class))).thenAnswer(inv -> inv.getArgument(0));

        FacilityRequest updateRequest =
                new FacilityRequest(1L, FacilityType.CLINIC, "عيادة القرية", "عيادة صحية", null);

        FacilityResponse response = service.update(10L, updateRequest);

        assertThat(response.name()).isEqualTo("عيادة القرية");
        assertThat(response.facilityType()).isEqualTo(FacilityType.CLINIC);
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
    Facility existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));
    when(repository.save(any(Facility.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    assertThat(existing.isDeleted()).isTrue();
    verify(repository).save(existing);
    verify(repository, never()).delete(any(Facility.class));

    verify(auditService).record(
            eq(AuditEntityType.FACILITY),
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
        Page<Facility> page =
                new PageImpl<>(List.of(sampleEntity(1L), sampleEntity(2L)), pageable, 2);
        when(repository.findByVillageIdAndDeletedFalse(1L, pageable)).thenReturn(page);

        Page<FacilityResponse> result = service.listByVillage(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(FacilityResponse::id).containsExactly(1L, 2L);
    }

@Test
void create_recordsAuditEntry() {
    when(repository.save(any(Facility.class)))
            .thenAnswer(inv -> {
                Facility facility = inv.getArgument(0);
                facility.setId(10L);
                return facility;
            });

    service.create(sampleRequest(), "sadeel");

    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.FACILITY),
            eq(10L),
            eq(AuditAction.CREATE),
            isNull(),
            isNull(),
            afterCaptor.capture()
    );

    JsonNode after = afterCaptor.getValue();

    assertThat(after.get("facilityType").asText())
            .isEqualTo("SCHOOL");
    assertThat(after.get("sourceId").asLong())
            .isEqualTo(5L);
    assertThat(after.get("deleted").asBoolean())
            .isFalse();
}

@Test
void update_recordsOnlyChangedFields() {
    Facility existing = sampleEntity(10L);
    String originalName = existing.getName();

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));
    when(repository.save(any(Facility.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    FacilityRequest request = new FacilityRequest(
            existing.getVillageId(),
            existing.getFacilityType(),
            "Updated Facility Name",
            existing.getDescription(),
            existing.getSourceId()
    );

    service.update(10L, request);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.FACILITY),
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
            .isEqualTo("Updated Facility Name");
}

@Test
void update_withoutChanges_doesNotRecordAudit() {
    Facility existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));
    when(repository.save(any(Facility.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.update(10L, sampleRequest());

    verify(auditService, never()).record(
            any(), any(), any(), any(), any(), any()
    );
}

@Test
void delete_recordsBeforeAndAfterSnapshots() {
    Facility existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));
    when(repository.save(any(Facility.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);
    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.FACILITY),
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