package com.qaryati.map.application;

import com.qaryati.village.domain.Governorate;
import com.qaryati.village.infra.GovernorateRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GovernorateBoundaryMatchingTest {

    @Test
    void matchesGovernoratesUsingDatabaseNames() throws Exception {
        GovernorateRepository repository = mock(GovernorateRepository.class);

        Governorate nablus = new Governorate();
        nablus.setId(1L);
        nablus.setNameEn("Nablus");

        Governorate ramallah = new Governorate();
        ramallah.setId(2L);
        ramallah.setNameEn("Ramallah and Al-Bireh");

        Governorate unknown = new Governorate();
        unknown.setId(3L);
        unknown.setNameEn("Unknown");

        when(repository.findAll())
                .thenReturn(List.of(nablus, ramallah, unknown));

        GovernorateBoundaryService service =
                new GovernorateBoundaryService(repository);

        List<Governorate> result =
                service.findGovernoratesForBoundaries();

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(g -> g.getId().equals(1L)));
        assertTrue(result.stream().anyMatch(g -> g.getId().equals(2L)));

        verify(repository).findAll();
    }
}