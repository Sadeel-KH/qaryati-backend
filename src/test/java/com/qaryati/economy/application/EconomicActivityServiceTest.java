package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditService;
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
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void get_softDeleted_throws() {
        EconomicActivity deleted = sampleEntity(10L);
        deleted.setDeleted(true);
        when(repository.findById(10L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.get(10L))
                .isInstanceOf(ResourceNotFoundException.class);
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
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void delete_setsDeletedFlagInsteadOfRemoving() {
        EconomicActivity existing = sampleEntity(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));

        service.delete(10L);

        assertThat(existing.isDeleted()).isTrue();
        verify(repository).save(existing);
        verify(repository, never()).delete(any(EconomicActivity.class));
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
        Page<EconomicActivity> page =
                new PageImpl<>(List.of(sampleEntity(1L), sampleEntity(2L)), pageable, 2);
        when(repository.findByVillageIdAndDeletedFalse(1L, pageable)).thenReturn(page);

        Page<EconomicActivityResponse> result = service.listByVillage(1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(EconomicActivityResponse::id).containsExactly(1L, 2L);
    }
}