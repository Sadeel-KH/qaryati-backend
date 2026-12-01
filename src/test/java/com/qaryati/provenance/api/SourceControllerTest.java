
package com.qaryati.provenance.api;

import com.qaryati.provenance.application.SourceService;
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
class SourceControllerTest {

    @Mock
    private SourceService sourceService;

    @InjectMocks
    private SourceController controller;

    @Test
    void getAll_returnsAllSources() {
        Source first = createSource(1L, "Census Report");
        Source second = createSource(2L, "Research Paper");

        when(sourceService.getAll())
                .thenReturn(List.of(first, second));

        ResponseEntity<List<SourceController.SourceResponse>> response =
                controller.getAll();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals("Census Report", response.getBody().get(0).title());
        assertEquals("Research Paper", response.getBody().get(1).title());

        verify(sourceService).getAll();
    }

    @Test
    void getAll_returnsEmptyListWhenNoSourcesExist() {
        when(sourceService.getAll()).thenReturn(List.of());

        ResponseEntity<List<SourceController.SourceResponse>> response =
                controller.getAll();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
    }

    @Test
    void getById_returnsSource() {
        Source source = createSource(1L, "Census Report");

        when(sourceService.getById(1L)).thenReturn(source);

        ResponseEntity<SourceController.SourceResponse> response =
                controller.getById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().id());
        assertEquals("Census Report", response.getBody().title());

        verify(sourceService).getById(1L);
    }

    @Test
    void create_returnsCreatedSource() {
        Source saved = createSource(1L, "New Census");

        when(sourceService.create(any(Source.class)))
                .thenReturn(saved);

        SourceController.CreateSourceRequest request =
                new SourceController.CreateSourceRequest(
                        "New Census",
                        "PCBS",
                        SourceType.CENSUS,
                        "https://example.com",
                        LocalDate.of(2020, 5, 10),
                        "Census description"
                );

        ResponseEntity<SourceController.SourceResponse> response =
                controller.create(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().id());
        assertEquals("New Census", response.getBody().title());

        verify(sourceService).create(argThat(source ->
                source.getId() == null
                        && "New Census".equals(source.getTitle())
                        && "PCBS".equals(source.getOrganization())
                        && source.getSourceType() == SourceType.CENSUS
        ));
    }

    @Test
    void update_returnsUpdatedSource() {
        Source updated = createSource(1L, "Updated Census");

        when(sourceService.update(eq(1L), any(Source.class)))
                .thenReturn(updated);

        SourceController.UpdateSourceRequest request =
                new SourceController.UpdateSourceRequest(
                        "Updated Census",
                        "PCBS",
                        SourceType.CENSUS,
                        "https://example.com/updated",
                        LocalDate.of(2021, 6, 15),
                        "Updated description"
                );

        ResponseEntity<SourceController.SourceResponse> response =
                controller.update(1L, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().id());
        assertEquals("Updated Census", response.getBody().title());

        verify(sourceService).update(eq(1L), argThat(source ->
                source.getId().equals(1L)
                        && "Updated Census".equals(source.getTitle())
                        && "PCBS".equals(source.getOrganization())
        ));
    }

    @Test
    void delete_returnsNoContent() {
        ResponseEntity<Void> response = controller.delete(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());

        verify(sourceService).delete(1L);
    }

    @Test
    void getById_mapsAllSourceFields() {
        LocalDate publicationDate = LocalDate.of(2020, 5, 10);
        LocalDateTime createdAt = LocalDateTime.of(2020, 5, 11, 10, 30);
        LocalDateTime updatedAt = LocalDateTime.of(2020, 5, 12, 11, 30);

        Source source = new Source(
                5L,
                "Historical Report",
                "Research Organization",
                SourceType.REPORT,
                "https://example.com/report",
                publicationDate,
                "Historical population data",
                9L
        );

        source.setCreatedAt(createdAt);
        source.setUpdatedAt(updatedAt);

        when(sourceService.getById(5L)).thenReturn(source);

        ResponseEntity<SourceController.SourceResponse> response =
                controller.getById(5L);

        SourceController.SourceResponse result = response.getBody();

        assertNotNull(result);
        assertEquals(5L, result.id());
        assertEquals("Historical Report", result.title());
        assertEquals("Research Organization", result.organization());
        assertEquals(SourceType.REPORT, result.sourceType());
        assertEquals("https://example.com/report", result.url());
        assertEquals(publicationDate, result.publicationDate());
        assertEquals("Historical population data", result.description());
        assertEquals(9L, result.createdBy());
        assertEquals(createdAt, result.createdAt());
        assertEquals(updatedAt, result.updatedAt());
    }

    private Source createSource(Long id, String title) {
        return new Source(
                id,
                title,
                "PCBS",
                SourceType.CENSUS,
                "https://example.com",
                LocalDate.of(2020, 5, 10),
                "Test description",
                7L
        );
    }
}
