
package com.qaryati.security;

import com.qaryati.population.application.PopulationRecordService;
import com.qaryati.population.domain.PopulationRecord;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.security.application.JwtService;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Permission;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.PermissionRepository;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.village.application.VillageService;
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
import org.springframework.test.web.servlet.ResultMatcher;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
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

    private static final String VALID_POPULATION =
            "{\"villageId\":1,\"population\":100,\"referenceYear\":2020}";

    private static final String VALID_VILLAGE =
            "{\"nameAr\":\"قرية\",\"governorateId\":1}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private PermissionRepository permissions;

    @MockitoBean
    private PopulationRecordService populationService;

    @MockitoBean
    private VillageService villageService;

    /**
     * Flyway is disabled in the test profile.
     * Therefore, seed the role and permission reference data in H2.
     * This is test-only data and does not modify production migrations.
     */
    @BeforeEach
    void seedRolesAndPermissions() {

        String[] permissionNames = {
                "VILLAGE_CREATE",
                "VILLAGE_UPDATE",
                "VILLAGE_DELETE",
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "POPULATION_VERIFY",
                "POPULATION_DELETE",
                "SOURCE_CREATE",
                "SOURCE_UPDATE",
                "SOURCE_DELETE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE",
                "CONTENT_VERIFY",
                "CONTENT_DELETE",
                "GEOCODING_USE",
                "AUDIT_READ",
                "USER_MANAGE"
        };

        for (String permissionName : permissionNames) {
            if (!permissions.existsByName(permissionName)) {
                permissions.save(new Permission(permissionName, "Test permission"));
            }
        }

        Map<String, Permission> permissionMap = new HashMap<>();

        for (Permission permission : permissions.findAll()) {
            permissionMap.put(permission.getName(), permission);
        }

        Set<String> allPermissions = Set.of(permissionNames);

        Set<String> contributorPermissions = Set.of(
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "SOURCE_CREATE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE"
        );

        Set<String> editorPermissions = Set.of(
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "SOURCE_CREATE",
                "SOURCE_UPDATE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE",
                "VILLAGE_CREATE",
                "VILLAGE_UPDATE",
                "GEOCODING_USE"
        );

        Set<String> reviewerPermissions = Set.of(
                "POPULATION_CREATE",
                "POPULATION_UPDATE",
                "SOURCE_CREATE",
                "CONTENT_CREATE",
                "CONTENT_UPDATE",
                "POPULATION_VERIFY",
                "CONTENT_VERIFY",
                "GEOCODING_USE",
                "AUDIT_READ"
        );

        saveRole(Role.ADMIN, "Administrator", allPermissions, permissionMap);
        saveRole(Role.REVIEWER, "Reviewer", reviewerPermissions, permissionMap);
        saveRole(Role.EDITOR, "Editor", editorPermissions, permissionMap);
        saveRole(Role.CONTRIBUTOR, "Contributor", contributorPermissions, permissionMap);
    }

    private void saveRole(
            String roleName,
            String description,
            Set<String> permissionNames,
            Map<String, Permission> permissionMap) {

        Role role = roles.findByName(roleName)
                .orElseGet(() -> new Role(roleName, description));

        role.setDescription(description);
        role.getPermissions().clear();

        for (String permissionName : permissionNames) {
            Permission permission = permissionMap.get(permissionName);

            if (permission == null) {
                throw new IllegalStateException(
                        "Missing test permission: " + permissionName
                );
            }

            role.getPermissions().add(permission);
        }

        roles.save(role);
    }

    // ---------- 401 / public endpoints ----------

    @Test
    void publicReadEndpointsWorkWithoutToken() throws Exception {
        mvc.perform(get("/api/v1/villages"))
                .andExpect(status().isOk());
    }

    @Test
    void writingWithoutTokenReturns401InUnifiedErrorFormat() throws Exception {
        mvc.perform(post("/api/v1/population-records")
                        .contentType(JSON)
                        .content(VALID_POPULATION))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void getEndpointsOutsideTheAllowlistRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/roles"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/geocoding/search").param("q", "Burqin"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/something-not-allowlisted"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- 403 / authorized ----------

    @Test
    void contributorCanSubmitDraftsButCannotVerifyOrReject() throws Exception {

        mvc.perform(post("/api/v1/population-records")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L))
                        .contentType(JSON)
                        .content(VALID_POPULATION))
                .andExpect(notDenied());

        mvc.perform(patch("/api/v1/population-records/5/verify")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mvc.perform(patch("/api/v1/population-records/5/reject")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L))
                        .contentType(JSON)
                        .content("{\"rejectionReason\":\"bad source\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reviewerCanVerifyAndHisIdFromTheTokenReachesTheService() throws Exception {

        PopulationRecord record = new PopulationRecord(
                5L, 1L, 100L, 2020, null, PopulationStatus.DRAFT, null
        );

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
                        .contentType(JSON)
                        .content(VALID_VILLAGE))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/villages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L))
                        .contentType(JSON)
                        .content(VALID_VILLAGE))
                .andExpect(notDenied());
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
    void userManagementAndGeocodingFollowTheirPermissions() throws Exception {

        mvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN, 9L)))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/geocoding/search").param("q", "Burqin")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.CONTRIBUTOR, 1L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void geocodingValidationErrorsUseTheUnifiedFormat() throws Exception {

        mvc.perform(get("/api/v1/geocoding/search")
                        .param("q", "Burqin")
                        .param("limit", "50")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.EDITOR, 3L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    // ---------- security headers & CORS ----------

    @Test
    void responsesCarrySecurityHeaders() throws Exception {

        mvc.perform(get("/api/v1/villages"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    @Test
    void allowedOriginPassesPreflightAndUnknownOriginIsRejected() throws Exception {

        mvc.perform(options("/api/v1/villages")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:3000"
                ));

        mvc.perform(options("/api/v1/villages")
                        .header(HttpHeaders.ORIGIN, "http://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    // Authorized means the request passed security (status is neither 401 nor 403).
    private static ResultMatcher notDenied() {
        return result -> assertThat(result.getResponse().getStatus())
                .isNotIn(401, 403);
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
