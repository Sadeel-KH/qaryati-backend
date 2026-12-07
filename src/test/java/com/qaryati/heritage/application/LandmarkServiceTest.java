package com.qaryati.heritage.application;

import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.api.LandmarkResponse;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;
import com.qaryati.heritage.infra.LandmarkRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import static org.mockito.Mockito.times;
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

import java.math.BigDecimal;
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
class LandmarkServiceTest {

    @Mock
    private LandmarkRepository repository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private LandmarkService service;

    private LandmarkRequest sampleRequest() {
        return new LandmarkRequest(
                1L,
                "عين الماء",
                "Ain Al-Ma",
                LandmarkType.SPRING,
                "نبع قديم في القرية",
                new BigDecimal("31.532600"),
                new BigDecimal("35.098900"),
                5L);
    }

    private Landmark sampleEntity(Long id) {
        Landmark l = new Landmark();
        l.setId(id);
        l.setVillageId(1L);
        l.setNameAr("عين الماء");
        l.setNameEn("Ain Al-Ma");
        l.setLandmarkType(LandmarkType.SPRING);
        l.setDescription("نبع قديم في القرية");
        l.setLatitude(new BigDecimal("31.532600"));
        l.setLongitude(new BigDecimal("35.098900"));
        l.setSourceId(5L);
        return l;
    }

    @Test
    void create_savesEntityAndSetsCreatedBy() {
        when(repository.save(any(Landmark.class))).thenAnswer(inv -> inv.getArgument(0));

        LandmarkResponse response = service.create(sampleRequest(), "sadeel");

        ArgumentCaptor<Landmark> captor = ArgumentCaptor.forClass(Landmark.class);
        verify(repository).save(captor.capture());
        Landmark saved = captor.getValue();

        assertThat(saved.getCreatedBy()).isEqualTo("sadeel");
        assertThat(saved.getVillageId()).isEqualTo(1L);
        assertThat(saved.getNameAr()).isEqualTo("عين الماء");
        assertThat(saved.getLandmarkType()).isEqualTo(LandmarkType.SPRING);
        assertThat(saved.isDeleted()).isFalse();

        assertThat(response.nameAr()).isEqualTo("عين الماء");
        assertThat(response.sourceId()).isEqualTo(5L);
    }

    @Test
    void get_existing_returnsResponse() {
        when(repository.findById(10L)).thenReturn(Optional.of(sampleEntity(10L)));

        LandmarkResponse response = service.get(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.nameAr()).isEqualTo("عين الماء");
        assertThat(response.landmarkType()).isEqualTo(LandmarkType.SPRING);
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
        Landmark deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void update_changesFieldsAndSaves() {
        Landmark existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Landmark.class))).thenAnswer(inv -> inv.getArgument(0));

        LandmarkRequest updateRequest = new LandmarkRequest(
                1L,
                "المسجد القديم",
                "Old Mosque",
                LandmarkType.RELIGIOUS,
                "مسجد عمره مئات السنين",
                null,
                null,
                null);

        LandmarkResponse response = service.update(10L, updateRequest);

        assertThat(response.nameAr()).isEqualTo("المسجد القديم");
        assertThat(response.landmarkType()).isEqualTo(LandmarkType.RELIGIOUS);
        assertThat(response.latitude()).isNull();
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
    Landmark existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(Landmark.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    assertThat(existing.isDeleted()).isTrue();

    verify(repository).save(existing);
    verify(repository, never()).delete(any(Landmark.class));

    verify(auditService).record(
            eq(AuditEntityType.LANDMARK),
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
        Page<Landmark> page = new PageImpl<>(List.of(sampleEntity(1L), sampleEntity(2L)), pageable, 2);
        when(repository.findByVillageIdAndDeletedFalse(1L, pageable)).thenReturn(page);

        Page<LandmarkResponse> result = service.listByVillage(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(LandmarkResponse::id).containsExactly(1L, 2L);
    }
    @Test
void create_recordsAuditEntry() {
    when(repository.save(any(Landmark.class))).thenAnswer(inv -> {
        Landmark landmark = inv.getArgument(0);
        landmark.setId(10L);
        return landmark;
    });

    service.create(sampleRequest(), "sadeel");

    verify(auditService).record(
            eq(AuditEntityType.LANDMARK),
            eq(10L),
            eq(AuditAction.CREATE),
            isNull(),
            isNull(),
            any(JsonNode.class)
    );
}

@Test
void update_recordsChangedFields() {
    Landmark existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));
    when(repository.save(any(Landmark.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    LandmarkRequest request = new LandmarkRequest(
            1L,
            "اسم جديد",
            "New Name",
            LandmarkType.SPRING,
            "New description",
            new BigDecimal("31.532600"),
            new BigDecimal("35.098900"),
            5L
    );

    service.update(10L, request);

    verify(auditService).record(
            eq(AuditEntityType.LANDMARK),
            eq(10L),
            eq(AuditAction.UPDATE),
            isNull(),
            any(JsonNode.class),
            any(JsonNode.class)
    );
}

@Test
void delete_recordsAuditEntry() {
    Landmark existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));
    when(repository.save(any(Landmark.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.delete(10L);

    verify(auditService).record(
            eq(AuditEntityType.LANDMARK),
            eq(10L),
            eq(AuditAction.DELETE),
            isNull(),
            any(JsonNode.class),
            any(JsonNode.class)
    );
}
@Test
void update_recordsOnlyChangedFields() {
    Landmark existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(Landmark.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    LandmarkRequest request = new LandmarkRequest(
            1L,
            existing.getNameAr(),
            "Updated English Name",
            existing.getLandmarkType(),
            existing.getDescription(),
            existing.getLatitude(),
            existing.getLongitude(),
            existing.getSourceId()
    );

    service.update(10L, request);

    ArgumentCaptor<JsonNode> beforeCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    ArgumentCaptor<JsonNode> afterCaptor =
            ArgumentCaptor.forClass(JsonNode.class);

    verify(auditService).record(
            eq(AuditEntityType.LANDMARK),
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

    assertThat(before.get("nameEn").asText())
            .isEqualTo("Ain Al-Ma");

    assertThat(after.get("nameEn").asText())
            .isEqualTo("Updated English Name");
}

@Test
void update_withoutChanges_doesNotRecordAudit() {
    Landmark existing = sampleEntity(10L);

    when(repository.findById(10L))
            .thenReturn(Optional.of(existing));

    when(repository.save(any(Landmark.class)))
            .thenAnswer(inv -> inv.getArgument(0));

    service.update(10L, sampleRequest());

    verify(auditService, never()).record(
            any(), any(), any(), any(), any(), any()
    );
}
}