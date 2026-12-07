package com.qaryati.economy.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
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

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EconomyAuditTest {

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

    private EconomicActivity activity(long id) {
        EconomicActivity a = new EconomicActivity();
        a.setId(id);
        a.setVillageId(1L);
        a.setCategory(EconomicCategory.CROP);
        a.setName("x");
        return a;
    }

    private Facility facility(long id) {
        Facility f = new Facility();
        f.setId(id);
        f.setVillageId(1L);
        f.setFacilityType(FacilityType.SCHOOL);
        f.setName("x");
        return f;
    }

    @Test
    void activityCreate_recordsCreateWithAfterOnly() {
        when(activities.save(any(EconomicActivity.class))).thenAnswer(i -> {
            EconomicActivity a = i.getArgument(0);
            a.setId(5L);
            return a;
        });

        activityService.create(new EconomicActivityRequest(1L, EconomicCategory.CROP, "x", null, null), "u");

        verify(auditService).record(eq(AuditEntityType.ECONOMIC_ACTIVITY), eq(5L),
                eq(AuditAction.CREATE), isNull(), isNull(), notNull());
    }

    @Test
    void activityUpdate_recordsUpdateWithBeforeAndAfter() {
        when(activities.findById(10L)).thenReturn(Optional.of(activity(10L)));
        when(activities.save(any(EconomicActivity.class))).thenAnswer(i -> i.getArgument(0));

        activityService.update(10L, new EconomicActivityRequest(1L, EconomicCategory.INDUSTRY, "y", null, null));

        verify(auditService).record(eq(AuditEntityType.ECONOMIC_ACTIVITY), eq(10L),
                eq(AuditAction.UPDATE), isNull(), notNull(), notNull());
    }

    @Test
    void activityDelete_recordsDeleteWithBeforeOnly() {
        when(activities.findById(10L)).thenReturn(Optional.of(activity(10L)));

        activityService.delete(10L);

        verify(auditService).record(eq(AuditEntityType.ECONOMIC_ACTIVITY), eq(10L),
                eq(AuditAction.DELETE), isNull(), notNull(), isNull());
    }

    @Test
    void activityDelete_notFound_doesNotAudit() {
        when(activities.findById(99L)).thenReturn(Optional.empty());

        try {
            activityService.delete(99L);
        } catch (RuntimeException ignored) {
        }

        verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    void facilityCreate_recordsCreateWithAfterOnly() {
        when(facilities.save(any(Facility.class))).thenAnswer(i -> {
            Facility f = i.getArgument(0);
            f.setId(6L);
            return f;
        });

        facilityService.create(new FacilityRequest(1L, FacilityType.SCHOOL, "x", null, null), "u");

        verify(auditService).record(eq(AuditEntityType.FACILITY), eq(6L),
                eq(AuditAction.CREATE), isNull(), isNull(), notNull());
    }

    @Test
    void facilityUpdate_recordsUpdateWithBeforeAndAfter() {
        when(facilities.findById(10L)).thenReturn(Optional.of(facility(10L)));
        when(facilities.save(any(Facility.class))).thenAnswer(i -> i.getArgument(0));

        facilityService.update(10L, new FacilityRequest(1L, FacilityType.CLINIC, "y", null, null));

        verify(auditService).record(eq(AuditEntityType.FACILITY), eq(10L),
                eq(AuditAction.UPDATE), isNull(), notNull(), notNull());
    }

    @Test
    void facilityDelete_recordsDeleteWithBeforeOnly() {
        when(facilities.findById(10L)).thenReturn(Optional.of(facility(10L)));

        facilityService.delete(10L);

        verify(auditService).record(eq(AuditEntityType.FACILITY), eq(10L),
                eq(AuditAction.DELETE), isNull(), notNull(), isNull());
    }
}