
package com.qaryati.provenance.api;

import com.qaryati.provenance.application.SourceService;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.domain.SourceType;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.qaryati.security.application.AuthenticatedUser;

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
   void getAll_returnsPaginatedSources() {
    Source first = createSource(1L, "Census Report");
    Source second = createSource(2L, "Research Paper");

    PageRequest pageable =
            PageRequest.of(0, 20, Sort.by("id"));

    when(sourceService.getAll(pageable))
            .thenReturn(new PageImpl<>(
                    List.of(first, second), pageable, 2));

    ResponseEntity<SourceController.SourcePageResponse> response =
            controller.getAll(0, 20);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(2, response.getBody().content().size());
    assertEquals(0, response.getBody().page());
    assertEquals(20, response.getBody().size());
    assertEquals(2L, response.getBody().totalElements());
    assertEquals(1, response.getBody().totalPages());

    assertEquals("Census Report",
            response.getBody().content().get(0).title());

    verify(sourceService).getAll(pageable);
}

   @Test
void getAll_returnsEmptyPageWhenNoSourcesExist() {
    PageRequest pageable =
            PageRequest.of(0, 20, Sort.by("id"));

    when(sourceService.getAll(pageable))
            .thenReturn(new PageImpl<>(
                    List.of(), pageable, 0));

    ResponseEntity<SourceController.SourcePageResponse> response =
            controller.getAll(0, 20);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertTrue(response.getBody().content().isEmpty());
    assertEquals(0L, response.getBody().totalElements());
    assertEquals(0, response.getBody().totalPages());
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

     AuthenticatedUser user = mock(AuthenticatedUser.class);
when(user.id()).thenReturn(7L);

ResponseEntity<SourceController.SourceResponse> response =
        controller.create(request, user);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().id());
        assertEquals("New Census", response.getBody().title());

      verify(sourceService).create(argThat(source ->
        source.getId() == null
                && "New Census".equals(source.getTitle())
                && "PCBS".equals(source.getOrganization())
                && source.getSourceType() == SourceType.CENSUS
                && Long.valueOf(7L).equals(source.getCreatedBy())
));

assertEquals(7L, response.getBody().createdBy());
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
    @Test
void getAll_rejectsNegativePage() {
    assertThrows(IllegalArgumentException.class,
            () -> controller.getAll(-1, 20));

    verifyNoInteractions(sourceService);
}
@Test
void getAll_rejectsZeroPageSize() {
    assertThrows(IllegalArgumentException.class,
            () -> controller.getAll(0, 0));

    verifyNoInteractions(sourceService);
}
@Test
void getAll_rejectsOversizedPage() {
    assertThrows(IllegalArgumentException.class,
            () -> controller.getAll(0, 101));

    verifyNoInteractions(sourceService);
}
@Test
void getAll_returnsSecondPage() {
    PageRequest pageable =
            PageRequest.of(1, 2, Sort.by("id"));

    Source third = createSource(3L, "Third Source");

    when(sourceService.getAll(pageable))
            .thenReturn(new PageImpl<>(
                    List.of(third), pageable, 3));

    var response = controller.getAll(1, 2);

    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().page());
    assertEquals(2, response.getBody().size());
    assertEquals(3L, response.getBody().totalElements());
    assertEquals(2, response.getBody().totalPages());
    assertEquals(1, response.getBody().content().size());
    assertEquals(3L, response.getBody().content().get(0).id());

    verify(sourceService).getAll(pageable);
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
