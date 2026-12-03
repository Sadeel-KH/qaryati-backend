package com.qaryati.heritage.api;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.heritage.application.LandmarkService;
import com.qaryati.heritage.domain.LandmarkType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LandmarkControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LandmarkService service;

    private static final String VALID_TYPE = LandmarkType.values()[0].name();

    private static String body(String nameAr, String latitude) {
        return """
                {"villageId": 1, "nameAr": "%s", "landmarkType": "%s", "latitude": %s}
                """.formatted(nameAr, VALID_TYPE, latitude);
    }

    private static RequestPostProcessor withAuthority(String authority) {
        return user("tester").authorities(new SimpleGrantedAuthority(authority));
    }

    // ---------- القراءة عامة ----------

    @Test
    void listByVillage_isPublic_returns200() throws Exception {
        when(service.listByVillage(eq(1L), any())).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/villages/1/landmarks"))
                .andExpect(status().isOk());
    }

    @Test
    void get_notFound_returns404() throws Exception {
        when(service.get(999L)).thenThrow(new ResourceNotFoundException("Landmark", 999L));

        mockMvc.perform(get("/api/v1/landmarks/999"))
                .andExpect(status().isNotFound());
    }

    // ---------- الأمان (401 / 403) ----------

    @Test
    void create_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/landmarks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("برج", "31.5")))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void create_withoutPermission_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/landmarks")
                        .with(withAuthority("CONTENT_DELETE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("برج", "31.5")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void delete_withoutPermission_returns403() throws Exception {
        mockMvc.perform(delete("/api/v1/landmarks/1")
                        .with(withAuthority("CONTENT_CREATE")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    // ---------- الـ validation (400) ----------

    @Test
    void create_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/landmarks")
                        .with(withAuthority("CONTENT_CREATE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("", "31.5")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void create_latitudeOutOfRange_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/landmarks")
                        .with(withAuthority("CONTENT_CREATE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("برج", "200")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    // ---------- النجاح (201 / 204) ----------

    @Test
    void create_valid_returns201WithLocation() throws Exception {
        LandmarkResponse created = mock(LandmarkResponse.class);
        when(created.id()).thenReturn(5L);
        when(service.create(any(), any())).thenReturn(created);

        mockMvc.perform(post("/api/v1/landmarks")
                        .with(withAuthority("CONTENT_CREATE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("برج", "31.5")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/landmarks/5"));
    }

    @Test
    void delete_withPermission_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/landmarks/1")
                        .with(withAuthority("CONTENT_DELETE")))
                .andExpect(status().isNoContent());
        verify(service).delete(1L);
    }
}