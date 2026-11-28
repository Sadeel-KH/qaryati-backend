/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security;

import com.jayway.jsonpath.JsonPath;
import com.qaryati.population.application.PopulationRecordService;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.security.application.JwtService;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.village.application.VillageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityPermissionsIntegrationTest {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private PopulationRecordService populationService;
    @MockitoBean
    private VillageService villageService;

    // ---------- anonymous access ----------

    @Test
    void readingIsPublic() throws Exception {
        mvc.perform(get("/api/v1/villages")).andExpect(status().isOk());
    }

    @Test
    void writingWithoutTokenReturns401InUnifiedErrorFormat() throws Exception {
        mvc.perform(post("/api/v1/population-records").contentType(JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void garbageTokenReturns401() throws Exception {
        mvc.perform(post("/api/v1/population-records")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token")
                        .contentType(JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ---------- role based rules ----------

    @Test
    void contributorCanCreateDraftsButNotVerify() throws Exception {
        // {} is an invalid body -> 400 proves the request passed security and reached validation
        mvc.perform(post("/api/v1/population-records")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L))
                        .contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/v1/population-records/5/verify")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void reviewerCanVerifyAndHisIdFromTheTokenReachesTheService() throws Exception {
        PopulationRecord record = new PopulationRecord(5L, 1L, 100L, 2020, null, PopulationStatus.DRAFT, null);
        when(populationService.verify(5L, 42L)).thenReturn(record);

        mvc.perform(patch("/api/v1/population-records/5/verify")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.REVIEWER, 42L)))
                .andExpect(status().isOk());

        verify(populationService).verify(eq(5L), eq(42L));
    }

    @Test
    void onlyEditorsAndAdminsCanCreateVillages() throws Exception {
        mvc.perform(post("/api/v1/villages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L))
                        .contentType(JSON).content("{}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/villages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L))
                        .contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest());   // passed security, failed validation
    }

    @Test
    void onlyAdminsCanDelete() throws Exception {
        mvc.perform(delete("/api/v1/villages/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L)))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/villages/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN, 9L)))
                .andExpect(status().isNoContent());
    }

    @Test
    void userManagementIsAdminOnly() throws Exception {
        mvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN, 9L)))
                .andExpect(status().isOk());
    }

    @Test
    void geocodingHelperIsNotPublic() throws Exception {
        mvc.perform(get("/api/v1/geocoding/search").param("q", "Burqin"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/geocoding/search").param("q", "Burqin")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void geocodingValidationErrorsUseTheUnifiedFormat() throws Exception {
        mvc.perform(get("/api/v1/geocoding/search").param("q", "Burqin").param("limit", "50")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    // ---------- register / login / me ----------

    @Test
    void registerLoginAndMeFlow() throws Exception {
        String username = "Layan" + System.nanoTime();
        String body = "{\"username\":\"%s\",\"password\":\"Passw0rd1\"}".formatted(username);

        mvc.perform(post("/api/v1/auth/register").contentType(JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CONTRIBUTOR"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mvc.perform(post("/api/v1/auth/register").contentType(JSON).content(body))
                .andExpect(status().isConflict());

        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        String token = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username.toLowerCase()));
    }

    @Test
    void wrongPasswordReturns401WithoutRevealingWhichPartWasWrong() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(JSON)
                        .content("{\"username\":\"nobody\",\"password\":\"Passw0rd1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void weakPasswordIsRejectedByValidation() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(JSON)
                        .content("{\"username\":\"validname\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    // ---------- CORS ----------

    @Test
    void allowedOriginPassesPreflight() throws Exception {
        mvc.perform(options("/api/v1/villages")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
    }

    @Test
    void unknownOriginIsRejected() throws Exception {
        mvc.perform(options("/api/v1/villages")
                        .header(HttpHeaders.ORIGIN, "http://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    private String bearer(Role role, long userId) {
        AppUser user = new AppUser("user" + userId, "unused", role);
        user.setId(userId);
        return "Bearer " + jwtService.issue(user).value();
    }
}