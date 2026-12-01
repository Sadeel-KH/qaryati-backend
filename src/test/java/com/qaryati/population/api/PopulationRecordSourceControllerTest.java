
package com.qaryati.population.api;

import com.qaryati.population.application.PopulationRecordSourceService;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.domain.SourceType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PopulationRecordSourceControllerTest {

    @Mock
    private PopulationRecordSourceService sourceService;

    @InjectMocks
    private PopulationRecordSourceController controller;

    @Test
    void linkSource_returnsCreated() {
        ResponseEntity<Void> response =
                controller.linkSource(1L, 2L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());

        verify(sourceService).linkSource(1L, 2L);
    }

    @Test
    void getSources_returnsMappedSources() {
        LocalDate publicationDate = LocalDate.of(2020, 5, 10);
        LocalDateTime createdAt = LocalDateTime.of(2020, 5, 11, 10, 30);
        LocalDateTime updatedAt = LocalDateTime.of(2020, 5, 12, 11, 30);

        Source source = new Source(
                2L,
                "Census Report",
                "Palestinian Central Bureau of Statistics",
                SourceType.CENSUS,
                "https://example.com/report",
                publicationDate,
                "Population census",
                7L
        );

        source.setCreatedAt(createdAt);
        source.setUpdatedAt(updatedAt);

        when(sourceService.getSources(1L))
                .thenReturn(List.of(source));

        ResponseEntity<List<PopulationRecordSourceController.SourceResponse>>
                response = controller.getSources(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());

        PopulationRecordSourceController.SourceResponse result =
                response.getBody().get(0);

        assertEquals(2L, result.id());
        assertEquals("Census Report", result.title());
        assertEquals(
                "Palestinian Central Bureau of Statistics",
                result.organization()
        );
        assertEquals(SourceType.CENSUS, result.sourceType());
        assertEquals("https://example.com/report", result.url());
        assertEquals(publicationDate, result.publicationDate());
        assertEquals("Population census", result.description());
        assertEquals(7L, result.createdBy());
        assertEquals(createdAt, result.createdAt());
        assertEquals(updatedAt, result.updatedAt());

        verify(sourceService).getSources(1L);
    }

    @Test
    void getSources_returnsEmptyListWhenNoSourcesExist() {
        when(sourceService.getSources(1L))
                .thenReturn(List.of());

        ResponseEntity<List<PopulationRecordSourceController.SourceResponse>>
                response = controller.getSources(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
    }

    @Test
    void unlinkSource_returnsNoContent() {
        ResponseEntity<Void> response =
                controller.unlinkSource(1L, 2L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());

        verify(sourceService).unlinkSource(1L, 2L);
    }

    @Test
    void getSources_returnsMultipleSources() {
        Source first = new Source(
                2L, "First Source", "Organization A",
                SourceType.CENSUS, null, null, null, 7L
        );

        Source second = new Source(
                3L, "Second Source", "Organization B",
                SourceType.REPORT, null, null, null, 8L
        );

        when(sourceService.getSources(1L))
                .thenReturn(List.of(first, second));

        ResponseEntity<List<PopulationRecordSourceController.SourceResponse>>
                response = controller.getSources(1L);

        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals("First Source", response.getBody().get(0).title());
        assertEquals("Second Source", response.getBody().get(1).title());
    }
}
