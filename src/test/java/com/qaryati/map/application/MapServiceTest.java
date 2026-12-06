package com.qaryati.map.application;

import com.qaryati.map.infra.MapLandmarkRepository;
import com.qaryati.village.infra.VillageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.qaryati.heritage.domain.LandmarkType;
import java.math.BigDecimal;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MapServiceTest {

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private MapLandmarkRepository landmarkRepository;

    @InjectMocks
    private MapService mapService;

    @Test
    void getLandmarksReturnsEmptyListWhenNoLandmarksExist() {
        when(landmarkRepository.findAllForMap())
                .thenReturn(List.of());

        var result = mapService.getLandmarks();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(landmarkRepository).findAllForMap();
    }

    @Test
    void getVillagesReturnsEmptyListWhenNoVillagesExist() {
        when(villageRepository.findAllForMap())
                .thenReturn(List.of());

        var result = mapService.getVillages();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(villageRepository).findAllForMap();
    }
    @Test
void getLandmarksMapsRepositoryDataCorrectly() {
    var landmark = mock(
            MapLandmarkRepository.MapLandmarkProjection.class
    );

    LandmarkType type = LandmarkType.values()[0];

    when(landmark.getId()).thenReturn(10L);
    when(landmark.getVillageId()).thenReturn(2L);
    when(landmark.getNameAr()).thenReturn("معلم تراثي تجريبي");
    when(landmark.getNameEn()).thenReturn("Test Landmark");
    when(landmark.getLandmarkType()).thenReturn(type);
    when(landmark.getLatitude())
            .thenReturn(new BigDecimal("32.460000"));
    when(landmark.getLongitude())
            .thenReturn(new BigDecimal("35.270000"));

    when(landmarkRepository.findAllForMap())
            .thenReturn(List.of(landmark));

    var result = mapService.getLandmarks();

    assertEquals(1, result.size());

    var response = result.get(0);

    assertEquals(10L, response.id());
    assertEquals(2L, response.villageId());
    assertEquals("معلم تراثي تجريبي", response.nameAr());
    assertEquals("Test Landmark", response.nameEn());
    assertEquals(type, response.landmarkType());
    assertEquals(
            new BigDecimal("32.460000"),
            response.latitude()
    );
    assertEquals(
            new BigDecimal("35.270000"),
            response.longitude()
    );

    verify(landmarkRepository).findAllForMap();
}
@Test
void getVillagesMapsRepositoryDataCorrectly() {
    var village = mock(
            VillageRepository.MapVillageProjection.class
    );

    when(village.getId()).thenReturn(1L);
    when(village.getNameAr()).thenReturn("عرابة");
    when(village.getNameEn()).thenReturn("Arraba");
    when(village.getGovernorateId()).thenReturn(3L);
    when(village.getGovernorateNameAr()).thenReturn("جنين");
    when(village.getLatitude())
            .thenReturn(new BigDecimal("32.400000"));
    when(village.getLongitude())
            .thenReturn(new BigDecimal("35.200000"));

    when(villageRepository.findAllForMap())
            .thenReturn(List.of(village));

    var result = mapService.getVillages();

    assertEquals(1, result.size());

    var response = result.get(0);

    assertEquals(1L, response.id());
    assertEquals("عرابة", response.nameAr());
    assertEquals("Arraba", response.nameEn());
    assertEquals(3L, response.governorateId());
    assertEquals("جنين", response.governorateNameAr());
    assertEquals(
            new BigDecimal("32.400000"),
            response.latitude()
    );
    assertEquals(
            new BigDecimal("35.200000"),
            response.longitude()
    );

    verify(villageRepository).findAllForMap();
}
}