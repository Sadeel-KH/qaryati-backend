package com.qaryati.map.api;

import com.qaryati.map.application.MapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.qaryati.config.PublicEndpoints;
import java.util.Arrays;
import com.qaryati.map.application.GovernorateBoundaryService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MapControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MapService mapService;
    @MockitoBean
    private GovernorateBoundaryService governorateBoundaryService;

    @Test
    void villagesAreAccessibleWithoutAuthentication() throws Exception {
        when(mapService.getVillages()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/map/villages")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void landmarksAreAccessibleWithoutAuthentication() throws Exception {
        when(mapService.getLandmarks()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/map/landmarks")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }
    @Test
void onlyExpectedMapEndpointsArePublic() {

    var publicGetEndpoints = Arrays.asList(PublicEndpoints.GET);

    assertTrue(
            publicGetEndpoints.contains("/api/v1/map/villages")
    );

    assertTrue(
            publicGetEndpoints.contains("/api/v1/map/landmarks")
    );
    assertTrue(
        publicGetEndpoints.contains("/api/v1/map/governorates")
);

    assertFalse(
            publicGetEndpoints.contains("/api/v1/map/**")
    );
}
@Test
void governoratesAreAccessibleWithoutAuthentication() throws Exception {
    when(governorateBoundaryService.getGovernoratesForMap())
            .thenReturn(List.of());

    mockMvc.perform(get("/api/v1/map/governorates")
                    .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
}
}