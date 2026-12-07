package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.domain.HeritageCategory;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HeritageItemServiceAuditTest {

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
    void create_writesCreateAudit() {
        when(repository.save(any(HeritageItem.class))).thenAnswer(inv -> {
            HeritageItem h = inv.getArgument(0);
            h.setId(7L);
            return h;
        });

        service.create(request(), "admin");

        verify(auditService).record(
                eq(AuditEntityType.HERITAGE_ITEM), eq(7L), eq(AuditAction.CREATE),
                isNull(), isNull(), any());
    }

    @Test
    void update_writesUpdateAudit() {
        HeritageItem existing = existing(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        service.update(7L, request());

        verify(auditService).record(
                eq(AuditEntityType.HERITAGE_ITEM), eq(7L), eq(AuditAction.UPDATE),
                isNull(), any(), any());
    }

    @Test
    void delete_writesDeleteAudit() {
        HeritageItem existing = existing(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        service.delete(7L);

        verify(auditService).record(
                eq(AuditEntityType.HERITAGE_ITEM), eq(7L), eq(AuditAction.DELETE),
                isNull(), any(), isNull());
    }

    private static HeritageItem existing(Long id) {
        HeritageItem h = new HeritageItem();
        h.setId(id);
        h.setVillageId(1L);
        h.setCategory(HeritageCategory.values()[0]);
        h.setName("old");
        return h;
    }

    private static HeritageItemRequest request() {
        return new HeritageItemRequest(
                1L, HeritageCategory.values()[0], "new", null, null);
    }
}