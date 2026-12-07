package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.domain.HeritageCategory;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HeritageItemServiceVersionTest {

    @Mock
    private HeritageItemRepository repository;

    @Mock
    private AuditService auditService;

    private HeritageItemService service;

    @BeforeEach
    void setUp() {
        service = new HeritageItemService(repository, auditService);
    }

    @Test
    void update_withMismatchedVersion_throwsConflictAndDoesNotSave() {
        HeritageItem existing = existingItem();
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        HeritageItemRequest stale = request(999L);

        assertThatThrownBy(() -> service.update(5L, stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
        verify(repository, never()).save(any(HeritageItem.class));
    }

    @Test
    void update_withoutVersion_stillUpdates() {
        HeritageItem existing = existingItem();
        when(repository.findById(5L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var response = service.update(5L, request(null));

        assertThat(response).isNotNull();
        verify(repository).save(existing);
    }

    private static HeritageItem existingItem() {
        HeritageItem item = new HeritageItem();
        item.setVillageId(1L);
        item.setCategory(HeritageCategory.values()[0]);
        item.setName("old");
        return item;
    }

    private static HeritageItemRequest request(Long version) {
        return new HeritageItemRequest(
                1L, HeritageCategory.values()[0], "new", null, null, version);
    }
}