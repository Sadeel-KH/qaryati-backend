package com.qaryati.village.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.village.api.VillageNameRequest;
import com.qaryati.village.api.VillageNameResponse;
import com.qaryati.village.api.VillageRelationRequest;
import com.qaryati.village.api.VillageRelationResponse;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VillageDetailsServiceTest {

    @Mock VillageRepository villages;
    @Mock VillageNameRepository names;
    @Mock VillageRelationRepository relations;

    VillageDetailsService service;

    @BeforeEach
    void setUp() {
        service = new VillageDetailsService(villages, names, relations);
    }

    private Village village(long id) {
        Village v = new Village();
        v.setId(id);
        return v;
    }

    @Test
    void addName_savesAndReturnsResponse() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));
        when(names.save(any(VillageName.class))).thenAnswer(i -> {
            VillageName n = i.getArgument(0);
            n.setId(7L);
            return n;
        });

        VillageNameResponse r = service.addName(2L,
                new VillageNameRequest(" Burqeen ", VillageNameType.TRANSLITERATION, "en", null));

        assertThat(r.id()).isEqualTo(7L);
        assertThat(r.name()).isEqualTo("Burqeen");
    }

    @Test
    void addName_unknownVillage_throwsNotFound() {
        when(villages.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addName(99L,
                new VillageNameRequest("x", VillageNameType.FORMER, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(names, never()).save(any());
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
    void addRelation_withoutTarget_throwsIllegalArgument() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));

        assertThatThrownBy(() -> service.addRelation(2L,
                new VillageRelationRequest(null, null, RelationType.NEIGHBOR, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(relations, never()).save(any());
    }

    @Test
    void addRelation_toSelf_throwsIllegalArgument() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));

        assertThatThrownBy(() -> service.addRelation(2L,
                new VillageRelationRequest(2L, null, RelationType.NEIGHBOR, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void addRelation_toNamedPlace_saves() {
        when(villages.findByIdAndDeletedFalse(2L)).thenReturn(Optional.of(village(2)));
        when(relations.save(any(VillageRelation.class))).thenAnswer(i -> {
            VillageRelation rel = i.getArgument(0);
            rel.setId(9L);
            return rel;
        });

        VillageRelationResponse r = service.addRelation(2L,
                new VillageRelationRequest(null, "جنين", RelationType.NEAREST_CITY, new BigDecimal("12")));

        assertThat(r.id()).isEqualTo(9L);
        assertThat(r.relatedPlaceName()).isEqualTo("جنين");
        assertThat(r.relatedVillageId()).isNull();
    }
}