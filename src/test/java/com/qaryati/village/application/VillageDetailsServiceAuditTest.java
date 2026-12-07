package com.qaryati.village.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.village.api.VillageNameRequest;
import com.qaryati.village.api.VillageRelationRequest;
import com.qaryati.village.domain.RelationType;
import com.qaryati.village.domain.Village;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.domain.VillageNameType;
import com.qaryati.village.domain.VillageRelation;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRelationRepository;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VillageDetailsServiceAuditTest {

    @Mock VillageRepository villages;
    @Mock VillageNameRepository names;
    @Mock VillageRelationRepository relations;
    @Mock AuditService auditService;

    VillageDetailsService service;

    @BeforeEach
    void setUp() {
        service = new VillageDetailsService(villages, names, relations, auditService);
    }

    private Village village(long id) {
        Village v = new Village();
        v.setId(id);
        return v;
    }

    private void verifyVillageUpdateAudited() {
        verify(auditService).record(
                eq(AuditEntityType.VILLAGE), eq(2L), eq(AuditAction.UPDATE),
                isNull(), any(), any());
    }

    @Test
    void addName_recordsVillageUpdateAudit() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));
        when(names.save(any(VillageName.class))).thenAnswer(i -> i.getArgument(0));

        service.addName(2L, new VillageNameRequest("Burqeen", VillageNameType.TRANSLITERATION, "en", null));

        verifyVillageUpdateAudited();
    }

    @Test
    void addName_unknownVillage_doesNotAudit() {
        when(villages.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addName(99L,
                new VillageNameRequest("x", VillageNameType.FORMER, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    void deleteName_recordsVillageUpdateAudit() {
        VillageName n = new VillageName();
        n.setId(5L);
        n.setVillage(village(2));
        when(names.findById(5L)).thenReturn(Optional.of(n));

        service.deleteName(2L, 5L);

        verifyVillageUpdateAudited();
    }

    @Test
    void addRelation_recordsVillageUpdateAudit() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));
        when(relations.save(any(VillageRelation.class))).thenAnswer(i -> i.getArgument(0));

        service.addRelation(2L, new VillageRelationRequest(null, "Jenin", RelationType.NEAREST_CITY, null));

        verifyVillageUpdateAudited();
    }

    @Test
    void deleteRelation_recordsVillageUpdateAudit() {
        VillageRelation rel = new VillageRelation();
        rel.setId(11L);
        rel.setVillage(village(2));
        when(relations.findById(11L)).thenReturn(Optional.of(rel));

        service.deleteRelation(2L, 11L);

        verifyVillageUpdateAudited();
    }

    @Test
    void addRelation_invalid_doesNotAudit() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));

        assertThatThrownBy(() -> service.addRelation(2L,
                new VillageRelationRequest(null, null, RelationType.NEIGHBOR, null)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
    }
}