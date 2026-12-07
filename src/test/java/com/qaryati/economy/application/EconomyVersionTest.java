package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.economy.api.EconomicActivityRequest;
import com.qaryati.economy.api.FacilityRequest;
import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.domain.EconomicCategory;
import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.domain.FacilityType;
import com.qaryati.economy.infra.EconomicActivityRepository;
import com.qaryati.economy.infra.FacilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EconomyVersionTest {

    @Mock EconomicActivityRepository activities;
    @Mock FacilityRepository facilities;
    @Mock AuditService auditService;

    EconomicActivityService activityService;
    FacilityService facilityService;

    @BeforeEach
    void setUp() {
        activityService = new EconomicActivityService(activities, auditService);
        facilityService = new FacilityService(facilities, auditService);
    }

    private EconomicActivity activity() {
        EconomicActivity a = new EconomicActivity();
        a.setId(10L);
        a.setVillageId(1L);
        a.setCategory(EconomicCategory.CROP);
        a.setName("x");
        a.setVersion(3L);
        return a;
    }

    private Facility facility() {
        Facility f = new Facility();
        f.setId(10L);
        f.setVillageId(1L);
        f.setFacilityType(FacilityType.SCHOOL);
        f.setName("x");
        f.setVersion(3L);
        return f;
    }

    @Test
    void activityUpdate_staleVersion_throwsAndDoesNotSave() {
        when(activities.findById(10L)).thenReturn(Optional.of(activity()));

        assertThatThrownBy(() -> activityService.update(10L,
                new EconomicActivityRequest(1L, EconomicCategory.CROP, "y", null, null, 2L)))
                .isInstanceOf(OptimisticLockingFailureException.class);

        verify(activities, never()).save(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    void activityUpdate_matchingVersion_saves() {
        when(activities.findById(10L)).thenReturn(Optional.of(activity()));
        when(activities.save(any(EconomicActivity.class))).thenAnswer(i -> i.getArgument(0));

        assertThatCode(() -> activityService.update(10L,
                new EconomicActivityRequest(1L, EconomicCategory.CROP, "y", null, null, 3L)))
                .doesNotThrowAnyException();

        verify(activities).save(any(EconomicActivity.class));
    }

    @Test
    void facilityUpdate_staleVersion_throwsAndDoesNotSave() {
        when(facilities.findById(10L)).thenReturn(Optional.of(facility()));

        assertThatThrownBy(() -> facilityService.update(10L,
                new FacilityRequest(1L, FacilityType.SCHOOL, "y", null, null, 2L)))
                .isInstanceOf(OptimisticLockingFailureException.class);

        verify(facilities, never()).save(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    void facilityUpdate_matchingVersion_saves() {
        when(facilities.findById(10L)).thenReturn(Optional.of(facility()));
        when(facilities.save(any(Facility.class))).thenAnswer(i -> i.getArgument(0));

        assertThatCode(() -> facilityService.update(10L,
                new FacilityRequest(1L, FacilityType.SCHOOL, "y", null, null, 3L)))
                .doesNotThrowAnyException();

        verify(facilities).save(any(Facility.class));
    }
}