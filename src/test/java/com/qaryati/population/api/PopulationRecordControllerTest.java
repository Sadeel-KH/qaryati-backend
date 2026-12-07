
package com.qaryati.population.api;

import com.qaryati.population.application.PopulationRecordService;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.security.application.AuthenticatedUser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PopulationRecordControllerTest {

    @Mock
    private PopulationRecordService populationRecordService;

    @InjectMocks
    private PopulationRecordController controller;

    @Test
    void create_returnsCreatedResponseAndSavesDraftRecord() {
        var request = new PopulationRecordController.CreatePopulationRecordRequest(
                10L, 1500L, 2020, LocalDate.of(2020, 6, 1), "Census data"
        );

        PopulationRecord saved = draftRecord(1L, 10L, 1500L);

        when(populationRecordService.create(any())).thenReturn(saved);

        ResponseEntity<PopulationRecordController.PopulationRecordResponse> response =
                controller.create(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().id());
        assertEquals(10L, response.getBody().villageId());
        assertEquals(1500L, response.getBody().population());
        assertEquals(PopulationStatus.DRAFT, response.getBody().status());

        ArgumentCaptor<PopulationRecord> captor =
                ArgumentCaptor.forClass(PopulationRecord.class);

        verify(populationRecordService).create(captor.capture());

        assertEquals(10L, captor.getValue().getVillageId());
        assertEquals(1500L, captor.getValue().getPopulation());
        assertEquals(2020, captor.getValue().getReferenceYear());
        assertEquals(PopulationStatus.DRAFT, captor.getValue().getStatus());
    }

    @Test
    void update_returnsUpdatedRecord() {
        var request = new PopulationRecordController.UpdatePopulationRecordRequest(
                10L, 2300L, 2021, LocalDate.of(2021, 1, 1), "Updated data"
        );

        PopulationRecord updated = new PopulationRecord(
                1L,
                10L,
                2300L,
                2021,
                LocalDate.of(2021, 1, 1),
                PopulationStatus.DRAFT,
                "Updated data"
        );

        when(populationRecordService.update(eq(1L), any()))
                .thenReturn(updated);

        ResponseEntity<PopulationRecordController.PopulationRecordResponse> response =
                controller.update(1L, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2300L, response.getBody().population());
        assertEquals(2021, response.getBody().referenceYear());
        assertEquals(LocalDate.of(2021, 1, 1), response.getBody().referenceDate());
        assertEquals("Updated data", response.getBody().notes());

        verify(populationRecordService).update(eq(1L), any());
    }

    @Test
    void verify_returnsVerifiedRecordAndUsesAuthenticatedUserId() {
        AuthenticatedUser user = authenticatedUser(41L);

        PopulationRecord verified = new PopulationRecord(
                1L, 10L, 1500L, 2020,
                null, PopulationStatus.VERIFIED, "Verified",
                null, 41L, LocalDateTime.now()
        );

        when(populationRecordService.verify(1L, 41L))
                .thenReturn(verified);

        ResponseEntity<PopulationRecordController.PopulationRecordResponse> response =
                controller.verify(1L, user);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(PopulationStatus.VERIFIED, response.getBody().status());
        assertEquals(41L, response.getBody().reviewedBy());

        verify(populationRecordService).verify(1L, 41L);
    }

    @Test
    void reject_returnsRejectedRecordAndUsesAuthenticatedUserId() {
        AuthenticatedUser user = authenticatedUser(42L);

        var request = new PopulationRecordController.RejectPopulationRecordRequest(
                "Conflicting sources"
        );

        PopulationRecord rejected = new PopulationRecord(
                1L, 10L, 1500L, 2020,
                null, PopulationStatus.REJECTED, "Census data",
                "Conflicting sources", 42L, LocalDateTime.now()
        );

        when(populationRecordService.reject(
                1L, "Conflicting sources", 42L
        )).thenReturn(rejected);

        ResponseEntity<PopulationRecordController.PopulationRecordResponse> response =
                controller.reject(1L, request, user);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(PopulationStatus.REJECTED, response.getBody().status());
        assertEquals("Conflicting sources", response.getBody().rejectionReason());
        assertEquals(42L, response.getBody().reviewedBy());

        verify(populationRecordService).reject(
                1L, "Conflicting sources", 42L
        );
    }

    @Test
    void getById_returnsRequestedRecord() {
        PopulationRecord record = draftRecord(1L, 10L, 1500L);

        when(populationRecordService.getById(1L))
                .thenReturn(record);

        ResponseEntity<PopulationRecordController.PopulationRecordResponse> response =
                controller.getById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().id());
        assertEquals(1500L, response.getBody().population());

        verify(populationRecordService).getById(1L);
    }

   @Test
void getByVillageId_returnsPaginatedRecords() {
    List<PopulationRecord> records = List.of(
            draftRecord(1L, 10L, 1500L),
            draftRecord(2L, 10L, 2300L)
    );

    PageRequest pageable = PageRequest.of(0, 20);

    when(populationRecordService.getByVillageId(10L, pageable))
            .thenReturn(new PageImpl<>(records, pageable, 2));

    var response = controller.getByVillageId(10L, 0, 20);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(2, response.getBody().content().size());
    assertEquals(0, response.getBody().page());
    assertEquals(20, response.getBody().size());
    assertEquals(2L, response.getBody().totalElements());
    assertEquals(1, response.getBody().totalPages());

    assertEquals(1500L,
            response.getBody().content().get(0).population());
    assertEquals(2300L,
            response.getBody().content().get(1).population());

    verify(populationRecordService)
            .getByVillageId(10L, pageable);
}

   @Test
void getByVillageId_returnsEmptyPageWhenNoRecordsExist() {
    PageRequest pageable = PageRequest.of(0, 20);

    when(populationRecordService.getByVillageId(10L, pageable))
            .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    var response = controller.getByVillageId(10L, 0, 20);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertTrue(response.getBody().content().isEmpty());
    assertEquals(0L, response.getBody().totalElements());
    assertEquals(0, response.getBody().totalPages());
}
@Test
void getByVillageId_rejectsNegativePage() {
    assertThrows(IllegalArgumentException.class,
            () -> controller.getByVillageId(10L, -1, 20));

    verifyNoInteractions(populationRecordService);
}

@Test
void getByVillageId_rejectsZeroPageSize() {
    assertThrows(IllegalArgumentException.class,
            () -> controller.getByVillageId(10L, 0, 0));

    verifyNoInteractions(populationRecordService);
}

@Test
void getByVillageId_rejectsOversizedPage() {
    assertThrows(IllegalArgumentException.class,
            () -> controller.getByVillageId(10L, 0, 101));

    verifyNoInteractions(populationRecordService);
}

    private static PopulationRecord draftRecord(
            Long id, Long villageId, Long population) {

        return new PopulationRecord(
                id,
                villageId,
                population,
                2020,
                null,
                PopulationStatus.DRAFT,
                "Test notes"
        );
    }

    private static AuthenticatedUser authenticatedUser(Long id) {
        return new AuthenticatedUser(
                id,
                "reviewer@qaryati.com",
                Set.of("ADMIN"),
                Set.of("POPULATION_VERIFY")
        );
    }
}
