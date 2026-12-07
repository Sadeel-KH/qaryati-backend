package com.qaryati.heritage.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;
import com.qaryati.heritage.infra.LandmarkRepository;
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
class LandmarkServiceVersionTest {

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
    void update_withMismatchedVersion_throwsConflictAndDoesNotSave() {
        Landmark existing = existingLandmark();
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        LandmarkRequest stale = request(999L);

        assertThatThrownBy(() -> service.update(5L, stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
        verify(repository, never()).save(any(Landmark.class));
    }

    @Test
    void update_withoutVersion_stillUpdates() {
        Landmark existing = existingLandmark();
        when(repository.findById(5L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var response = service.update(5L, request(null));

        assertThat(response).isNotNull();
        verify(repository).save(existing);
    }

    private static Landmark existingLandmark() {
        Landmark landmark = new Landmark();
        landmark.setVillageId(1L);
        landmark.setNameAr("old");
        landmark.setLandmarkType(LandmarkType.values()[0]);
        return landmark;
    }

    private static LandmarkRequest request(Long version) {
        return new LandmarkRequest(
                1L, "new", null, LandmarkType.values()[0],
                null, null, null, null, version);
    }
}