package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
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
class HistoricalEventServiceVersionTest {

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
    void update_withMismatchedVersion_throwsConflictAndDoesNotSave() {
        HistoricalEvent existing = existingEvent();
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        HistoricalEventRequest stale = request(999L);

        assertThatThrownBy(() -> service.update(5L, stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
        verify(repository, never()).save(any(HistoricalEvent.class));
    }

    @Test
    void update_withoutVersion_stillUpdates() {
        HistoricalEvent existing = existingEvent();
        when(repository.findById(5L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var response = service.update(5L, request(null));

        assertThat(response).isNotNull();
        verify(repository).save(existing);
    }

    private static HistoricalEvent existingEvent() {
        HistoricalEvent event = new HistoricalEvent();
        event.setVillageId(1L);
        event.setTitle("old");
        return event;
    }

    private static HistoricalEventRequest request(Long version) {
        return new HistoricalEventRequest(1L, "new", null, null, 5L, version);
    }
}