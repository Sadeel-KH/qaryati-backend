
package com.qaryati.population.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordSourceEntity;
import com.qaryati.population.infra.PopulationRecordSourceRepository;
import com.qaryati.provenance.infra.SourceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PopulationRecordSourceServiceTest {

    @Mock
    private PopulationRecordSourceRepository links;

    @Mock
    private PopulationRecordJpaRepository populationRecords;

    @Mock
    private SourceRepository sources;

    private PopulationRecordSourceService service;

    @BeforeEach
    void setUp() {
        service = new PopulationRecordSourceService(
                links,
                populationRecords,
                sources);
    }

    @Test
    void linkSource_persistsAssociationUsingSharedSourceId() {
        when(populationRecords.existsById(4L)).thenReturn(true);
        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(false);

        service.linkSource(4L, 8L);

        ArgumentCaptor<PopulationRecordSourceEntity> captor =
                ArgumentCaptor.forClass(PopulationRecordSourceEntity.class);

        verify(links).save(captor.capture());

        assertThat(captor.getValue().getPopulationRecordId()).isEqualTo(4L);
        assertThat(captor.getValue().getSourceId()).isEqualTo(8L);
    }

    @Test
    void linkSource_missingPopulationRecord_throwsNotFound() {
        when(populationRecords.existsById(4L)).thenReturn(false);

        assertThatThrownBy(() -> service.linkSource(4L, 8L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(sources, never()).existsById(any());
        verify(links, never()).save(any());
    }

    @Test
    void linkSource_missingSource_throwsNotFound() {
        when(populationRecords.existsById(4L)).thenReturn(true);
        when(sources.existsById(8L)).thenReturn(false);

        assertThatThrownBy(() -> service.linkSource(4L, 8L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(links, never()).save(any());
    }

    @Test
    void linkSource_duplicateAssociation_throwsConflict() {
        when(populationRecords.existsById(4L)).thenReturn(true);
        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(true);

        assertThatThrownBy(() -> service.linkSource(4L, 8L))
                .isInstanceOf(IllegalStateException.class);

        verify(links, never()).save(any());
    }

    @Test
    void hasSources_returnsTrueWhenRecordHasLinkedSources() {
        when(populationRecords.existsById(4L)).thenReturn(true);
        when(links.existsByPopulationRecordId(4L)).thenReturn(true);

        boolean result = service.hasSources(4L);

        assertThat(result).isTrue();
    }

    @Test
    void hasSources_returnsFalseWhenRecordHasNoLinkedSources() {
        when(populationRecords.existsById(4L)).thenReturn(true);
        when(links.existsByPopulationRecordId(4L)).thenReturn(false);

        boolean result = service.hasSources(4L);

        assertThat(result).isFalse();
    }

    @Test
    void hasSources_missingPopulationRecord_throwsNotFound() {
        when(populationRecords.existsById(4L)).thenReturn(false);

        assertThatThrownBy(() -> service.hasSources(4L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(links, never()).existsByPopulationRecordId(4L);
    }

    @Test
    void unlinkSource_removesExistingAssociation() {
        PopulationRecordEntity record = mock(PopulationRecordEntity.class);
        when(record.getStatus()).thenReturn(PopulationStatus.DRAFT);
        when(populationRecords.findById(4L)).thenReturn(Optional.of(record));

        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(true);

        service.unlinkSource(4L, 8L);

        verify(links).deleteByPopulationRecordIdAndSourceId(4L, 8L);
    }


@Test
void unlinkSource_missingAssociation_doesNotDelete() {
    PopulationRecordEntity record = mock(PopulationRecordEntity.class);
    when(populationRecords.findById(4L)).thenReturn(Optional.of(record));

    when(sources.existsById(8L)).thenReturn(true);
    when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
            .thenReturn(false);

    assertThatThrownBy(() -> service.unlinkSource(4L, 8L))
            .isInstanceOf(IllegalArgumentException.class);

    verify(links, never())
            .deleteByPopulationRecordIdAndSourceId(4L, 8L);
}


    @Test
    void unlinkSource_verifiedRecordWithOneSource_rejectsDeletion() {
        PopulationRecordEntity record = mock(PopulationRecordEntity.class);
        when(record.getStatus()).thenReturn(PopulationStatus.VERIFIED);
        when(populationRecords.findById(4L)).thenReturn(Optional.of(record));

        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(true);
        when(links.findByPopulationRecordId(4L))
                .thenReturn(List.of(new PopulationRecordSourceEntity(4L, 8L)));

        assertThatThrownBy(() -> service.unlinkSource(4L, 8L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("last source");

        verify(links, never())
                .deleteByPopulationRecordIdAndSourceId(4L, 8L);
    }

    @Test
    void unlinkSource_verifiedRecordWithMultipleSources_allowsDeletion() {
        PopulationRecordEntity record = mock(PopulationRecordEntity.class);
        when(record.getStatus()).thenReturn(PopulationStatus.VERIFIED);
        when(populationRecords.findById(4L)).thenReturn(Optional.of(record));

        when(sources.existsById(8L)).thenReturn(true);
        when(links.existsByPopulationRecordIdAndSourceId(4L, 8L))
                .thenReturn(true);
        when(links.findByPopulationRecordId(4L))
                .thenReturn(List.of(
                        new PopulationRecordSourceEntity(4L, 8L),
                        new PopulationRecordSourceEntity(4L, 9L)));

        service.unlinkSource(4L, 8L);

        verify(links).deleteByPopulationRecordIdAndSourceId(4L, 8L);
    }
}
