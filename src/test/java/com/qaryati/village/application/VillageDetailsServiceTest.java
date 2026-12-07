package com.qaryati.village.application;

import com.qaryati.audit.application.AuditService;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.village.api.*;
import com.qaryati.village.domain.*;
import com.qaryati.village.infra.VillageNameRepository;
import com.qaryati.village.infra.VillageRelationRepository;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VillageDetailsServiceTest {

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

    @Test
    void addName_savesAndReturnsResponse() {
        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));
        when(names.save(any(VillageName.class))).thenAnswer(i -> {
            VillageName n = i.getArgument(0);
            n.setId(7L);
            return n;
        });

        VillageNameResponse r = service.addName(2L,
                new VillageNameRequest(" Burqeen ", VillageNameType.TRANSLITERATION, "en", null));

        assertThat(r.id()).isEqualTo(7L);
        assertThat(r.name()).isEqualTo("Burqeen");
        verify(names).save(any(VillageName.class));
    }

    @Test
    void addName_unknownVillage_throwsNotFound() {
        when(villages.findByIdAndDeletedFalse(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addName(99L,
                new VillageNameRequest("x", VillageNameType.FORMER, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(names, never()).save(any());
    }

    @Test
    void listNames_returnsNamesOrderedByRepository() {
        VillageName name = new VillageName();
        name.setId(7L);
        name.setName("Burqeen");
        name.setNameType(VillageNameType.TRANSLITERATION);

        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));
        when(names.findByVillageIdOrderByNameAsc(2L))
                .thenReturn(List.of(name));

        List<VillageNameResponse> result = service.listNames(2L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Burqeen");
    }

    @Test
    void deleteName_belongingToAnotherVillage_throwsNotFound() {
        VillageName n = new VillageName();
        n.setId(5L);
        n.setVillage(village(3));

        when(names.findById(5L)).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> service.deleteName(2L, 5L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(names, never()).delete(any());
    }

    @Test
    void deleteName_existingName_deletesSuccessfully() {
        VillageName n = new VillageName();
        n.setId(5L);
        n.setVillage(village(2));

        when(names.findById(5L)).thenReturn(Optional.of(n));

        service.deleteName(2L, 5L);

        verify(names).delete(n);
    }

    @Test
    void deleteName_missingName_throwsNotFound() {
        when(names.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteName(2L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void addRelation_withoutTarget_throwsIllegalArgument() {
        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));

        assertThatThrownBy(() -> service.addRelation(2L,
                new VillageRelationRequest(null, null, RelationType.NEIGHBOR, null)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(relations, never()).save(any());
    }

    @Test
    void addRelation_toSelf_throwsIllegalArgument() {
        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));

        assertThatThrownBy(() -> service.addRelation(2L,
                new VillageRelationRequest(2L, null, RelationType.NEIGHBOR, null)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(relations, never()).save(any());
    }

    @Test
    void addRelation_toNamedPlace_saves() {
        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));
        when(relations.save(any(VillageRelation.class))).thenAnswer(i -> {
            VillageRelation rel = i.getArgument(0);
            rel.setId(9L);
            return rel;
        });

        VillageRelationResponse r = service.addRelation(2L,
                new VillageRelationRequest(null, " Jenin ", RelationType.NEAREST_CITY,
                        new BigDecimal("12")));

        assertThat(r.id()).isEqualTo(9L);
        assertThat(r.relatedPlaceName()).isEqualTo("Jenin");
        assertThat(r.relatedVillageId()).isNull();
    }

    @Test
    void addRelation_toAnotherVillage_savesSuccessfully() {
        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));
        when(villages.findByIdAndDeletedFalse(3L))
                .thenReturn(Optional.of(village(3)));
        when(relations.save(any(VillageRelation.class))).thenAnswer(i -> {
            VillageRelation rel = i.getArgument(0);
            rel.setId(10L);
            return rel;
        });

        VillageRelationResponse result = service.addRelation(2L,
                new VillageRelationRequest(3L, null, RelationType.NEIGHBOR,
                        new BigDecimal("5")));

        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.relatedVillageId()).isEqualTo(3L);
        assertThat(result.relatedPlaceName()).isNull();
    }

    @Test
    void addRelation_unknownRelatedVillage_throwsNotFound() {
        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));
        when(villages.findByIdAndDeletedFalse(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addRelation(2L,
                new VillageRelationRequest(99L, null, RelationType.NEIGHBOR, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(relations, never()).save(any());
    }

    @Test
    void listRelations_returnsRelations() {
        VillageRelation relation = new VillageRelation();
        relation.setId(11L);
        relation.setRelatedPlaceName("Jenin");

        when(villages.findByIdAndDeletedFalse(2L))
                .thenReturn(Optional.of(village(2)));
        when(relations.findByVillageId(2L))
                .thenReturn(List.of(relation));

        List<VillageRelationResponse> result = service.listRelations(2L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).relatedPlaceName()).isEqualTo("Jenin");
    }

    @Test
    void deleteRelation_existingRelation_deletesSuccessfully() {
        VillageRelation relation = new VillageRelation();
        relation.setId(11L);
        relation.setVillage(village(2));

        when(relations.findById(11L)).thenReturn(Optional.of(relation));

        service.deleteRelation(2L, 11L);

        verify(relations).delete(relation);
    }

    @Test
    void deleteRelation_belongingToAnotherVillage_throwsNotFound() {
        VillageRelation relation = new VillageRelation();
        relation.setId(11L);
        relation.setVillage(village(3));

        when(relations.findById(11L)).thenReturn(Optional.of(relation));

        assertThatThrownBy(() -> service.deleteRelation(2L, 11L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(relations, never()).delete(any());
    }

    @Test
    void deleteRelation_missingRelation_throwsNotFound() {
        when(relations.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteRelation(2L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}