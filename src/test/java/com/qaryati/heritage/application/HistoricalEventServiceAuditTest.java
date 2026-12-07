package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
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
class HistoricalEventServiceAuditTest {

    @Mock
    private HistoricalEventRepository repository;

    @Mock
    private AuditService auditService;

    private HistoricalEventService service;

    @BeforeEach
    void setUp() {
        service = new HistoricalEventService(repository, auditService);
    }

    @Test
    void create_writesCreateAudit() {
        when(repository.save(any(HistoricalEvent.class))).thenAnswer(inv -> {
            HistoricalEvent e = inv.getArgument(0);
            e.setId(7L);
            return e;
        });

        service.create(request(), "admin");

        verify(auditService).record(
                eq(AuditEntityType.HISTORICAL_EVENT), eq(7L), eq(AuditAction.CREATE),
                isNull(), isNull(), any());
    }

    @Test
    void update_writesUpdateAudit() {
        HistoricalEvent existing = existing(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        service.update(7L, request());

        verify(auditService).record(
                eq(AuditEntityType.HISTORICAL_EVENT), eq(7L), eq(AuditAction.UPDATE),
                isNull(), any(), any());
    }

    @Test
    void delete_writesDeleteAudit() {
        HistoricalEvent existing = existing(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        service.delete(7L);

        verify(auditService).record(
                eq(AuditEntityType.HISTORICAL_EVENT), eq(7L), eq(AuditAction.DELETE),
                isNull(), any(), isNull());
    }

    private static HistoricalEvent existing(Long id) {
        HistoricalEvent e = new HistoricalEvent();
        e.setId(id);
        e.setVillageId(1L);
        e.setTitle("old");
        return e;
    }

    private static HistoricalEventRequest request() {
        return new HistoricalEventRequest(1L, "new", null, null, 5L);
    }
}