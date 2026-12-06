
package com.qaryati.village.api;

import com.qaryati.security.SecurityTestDataSeeder;
import com.qaryati.security.application.JwtService;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.PermissionRepository;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.village.application.VillageSourceService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VillageSourceSecurityIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private PermissionRepository permissions;

    @MockitoBean
    private VillageSourceService service;

    private SourceLinkResponse response;

    @BeforeEach
    void setUp() {
        new SecurityTestDataSeeder(roles, permissions).seed();

        response = new SourceLinkResponse(
                1L,
                "OVERVIEW",
                LocalDateTime.now(),
                "Historical Source",
                "Archive",
                "https://example.com"
        );
    }

    @Test
    void villageSourceReadEndpointsArePublic() throws Exception {

        when(service.getVillageSources(1L)).thenReturn(List.of(response));
        when(service.getNameSources(1L, 1L)).thenReturn(List.of(response));

        mvc.perform(get("/api/v1/villages/1/sources"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/villages/1/names/1/sources"))
                .andExpect(status().isOk());
    }

    @Test
    void contributorAndReviewerCannotManageVillageSources()
            throws Exception {

        for (String role : List.of(
                Role.CONTRIBUTOR,
                Role.REVIEWER
        )) {
            String token = bearer(role, 1L);

            mvc.perform(post("/api/v1/villages/1/sources")
                            .header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "sourceId": 1,
                                      "informationType": "OVERVIEW"
                                    }
                                    """))
                    .andExpect(status().isForbidden());

            mvc.perform(delete(
                            "/api/v1/villages/1/sources/1")
                            .param("informationType", "OVERVIEW")
                            .header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isForbidden());

            mvc.perform(post(
                            "/api/v1/villages/1/names/1/sources")
                            .header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"sourceId": 1}
                                    """))
                    .andExpect(status().isForbidden());

            mvc.perform(delete(
                            "/api/v1/villages/1/names/1/sources/1")
                            .header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(service);
    }

    @Test
    void editorsAndAdminsCanManageVillageSources()
            throws Exception {

        when(service.addVillageSource(
                eq(1L), any(VillageSourceRequest.class)
        )).thenReturn(response);

        when(service.addNameSource(
                eq(1L), eq(1L), any(VillageNameSourceRequest.class)
        )).thenReturn(response);

        for (String role : List.of(Role.EDITOR, Role.ADMIN)) {

            String token = bearer(role, 3L);

            mvc.perform(post("/api/v1/villages/1/sources")
                            .header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "sourceId": 1,
                                      "informationType": "OVERVIEW"
                                    }
                                    """))
                    .andExpect(status().isCreated());

            mvc.perform(delete(
                            "/api/v1/villages/1/sources/1")
                            .param("informationType", "OVERVIEW")
                            .header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isNoContent());

            mvc.perform(post(
                            "/api/v1/villages/1/names/1/sources")
                            .header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"sourceId": 1}
                                    """))
                    .andExpect(status().isCreated());

            mvc.perform(delete(
                            "/api/v1/villages/1/names/1/sources/1")
                            .header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isNoContent());
        }
    }

    @Test
    void managingVillageSourcesWithoutTokenReturns401()
            throws Exception {

        mvc.perform(post("/api/v1/villages/1/sources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceId": 1,
                                  "informationType": "OVERVIEW"
                                }
                                """))
                .andExpect(status().isUnauthorized());
                mvc.perform(post("/api/v1/villages/1/names/1/sources")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sourceId": 1}
                        """))
        .andExpect(status().isUnauthorized());

mvc.perform(delete("/api/v1/villages/1/names/1/sources/1"))
        .andExpect(status().isUnauthorized());

        mvc.perform(delete("/api/v1/villages/1/sources/1")
                        .param("informationType", "OVERVIEW"))
                .andExpect(status().isUnauthorized());
    }

    private String bearer(String roleName, long userId) {

        Role role = roles.findByName(roleName).orElseThrow();

        AppUser user = new AppUser(
                "user" + userId + "@test.local",
                "unused",
                Set.of(role)
        );

        user.setId(userId);

        return "Bearer " + jwtService.issue(user).value();
    }
}
