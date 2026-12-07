package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditService;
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

import java.util.List;
import com.qaryati.common.error.ResourceNotFoundException;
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
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void get_softDeleted_throws() {
        Facility deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(ResourceNotFoundException.class);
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
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void delete_setsDeletedFlagInsteadOfRemoving() {
        Facility existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));

        service.delete(10L);

        assertThat(existing.isDeleted()).isTrue();
        verify(repository).save(existing);
        verify(repository, never()).delete(any(Facility.class));
    }

    @Test
    void delete_notFound_throwsAndDoesNotSave() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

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
}