package com.qaryati.map.application;

import com.qaryati.map.api.MapGovernorateResponse;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.infra.GovernorateRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MapGovernorateResponseTest {

    @Test
    void returnsGovernorateWithCorrectGeometry() throws Exception {
        GovernorateRepository repository = mock(GovernorateRepository.class);

        Governorate nablus = new Governorate();
        nablus.setId(1L);
        nablus.setNameAr("نابلس");
        nablus.setNameEn("Nablus");

        when(repository.findAll()).thenReturn(List.of(nablus));

        GovernorateBoundaryService service =
                new GovernorateBoundaryService(repository);

        List<MapGovernorateResponse> result =
                service.getGovernoratesForMap();

        assertEquals(1, result.size());

        MapGovernorateResponse response = result.get(0);

        assertEquals(1L, response.id());
        assertEquals("نابلس", response.nameAr());
        assertEquals("Nablus", response.nameEn());

        assertNotNull(response.geometry());
        assertTrue(response.geometry().has("type"));
        assertTrue(response.geometry().has("coordinates"));

        verify(repository).findAll();
    }
}