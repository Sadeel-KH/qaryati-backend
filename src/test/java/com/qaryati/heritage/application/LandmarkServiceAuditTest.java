package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;
import com.qaryati.heritage.infra.LandmarkRepository;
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
class LandmarkServiceAuditTest {

    @Mock
    private LandmarkRepository repository;

    @Mock
    private AuditService auditService;

    private LandmarkService service;

    @BeforeEach
    void setUp() {
        service = new LandmarkService(repository, auditService);
    }

    @Test
    void create_writesCreateAudit() {
        when(repository.save(any(Landmark.class))).thenAnswer(inv -> {
            Landmark l = inv.getArgument(0);
            l.setId(7L);
            return l;
        });

        service.create(request(), "admin");

        verify(auditService).record(
                eq(AuditEntityType.LANDMARK), eq(7L), eq(AuditAction.CREATE),
                isNull(), isNull(), any());
    }

    @Test
    void update_writesUpdateAuditWithBeforeAndAfter() {
        Landmark existing = existing(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        service.update(7L, request());

        verify(auditService).record(
                eq(AuditEntityType.LANDMARK), eq(7L), eq(AuditAction.UPDATE),
                isNull(), any(), any());
    }

    @Test
    void delete_writesDeleteAudit() {
        Landmark existing = existing(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        service.delete(7L);

        verify(auditService).record(
                eq(AuditEntityType.LANDMARK), eq(7L), eq(AuditAction.DELETE),
                isNull(), any(), isNull());
    }

    private static Landmark existing(Long id) {
        Landmark l = new Landmark();
        l.setId(id);
        l.setVillageId(1L);
        l.setNameAr("old");
        l.setLandmarkType(LandmarkType.values()[0]);
        return l;
    }

    private static LandmarkRequest request() {
        return new LandmarkRequest(
                1L, "new", null, LandmarkType.values()[0], null, null, null, null);
    }
}