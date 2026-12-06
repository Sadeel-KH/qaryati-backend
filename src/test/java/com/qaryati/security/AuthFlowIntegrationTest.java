/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security;

import com.jayway.jsonpath.JsonPath;


import com.qaryati.security.application.RefreshTokenService;

import com.qaryati.security.infra.PermissionRepository;
import org.junit.jupiter.api.BeforeEach;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.RefreshToken;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.RefreshTokenRepository;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.security.infra.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "Passw0rd1";
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserRepository users;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private PermissionRepository permissions;
    @Autowired
    private RefreshTokenRepository refreshTokens;
    @Autowired
    private PasswordEncoder encoder;
    @Autowired
    private JwtEncoder jwtEncoder;
    @BeforeEach
void seedRolesAndPermissions() {
    new SecurityTestDataSeeder(roles, permissions).seed();
}

    // ---------- registration ----------

    @Test
    void registrationHashesThePasswordAndOnlyEverGrantsContributor() throws Exception {
        String email = uniqueEmail();

        // the request tries to sneak in a privileged role: it must be ignored
        mvc.perform(post("/api/v1/auth/register").contentType(JSON).content(
                        "{\"email\":\"%s\",\"password\":\"%s\",\"role\":\"ADMIN\",\"roles\":[\"ADMIN\"]}"
                                .formatted(email, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("CONTRIBUTOR"))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        AppUser saved = users.findByEmail(email).orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("$2");
        assertThat(saved.roleNames()).containsExactly(Role.CONTRIBUTOR);
    }

    @Test
    void duplicateEmailIsRejectedRegardlessOfCase() throws Exception {
        String email = uniqueEmail();
        register(email);

        mvc.perform(post("/api/v1/auth/register").contentType(JSON).content(body(email.toUpperCase(), PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void weakPasswordAndInvalidEmailAreRejectedWithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    // ---------- login ----------

    @Test
    void loginReturnsAccessAndRefreshTokens() throws Exception {
        String email = uniqueEmail();
        register(email);

        mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email));
    }

    @Test
    void invalidCredentialsReturn401WithoutSayingWhichPartWasWrong() throws Exception {
        String email = uniqueEmail();
        register(email);

        mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body(email, "WrongPass1")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body("nobody@example.com", PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void meReturnsTheAuthenticatedUsersIdentityRolesAndPermissions() throws Exception {
        String email = uniqueEmail();
        register(email);
        Tokens tokens = login(email);

        mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.access()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.roles[0]").value("CONTRIBUTOR"))
                .andExpect(jsonPath("$.permissions").isArray());
    }

    // ---------- invalid / expired JWT ----------

    @Test
    void garbageAndExpiredAccessTokensAreRejectedWith401() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        Instant past = Instant.now().minus(Duration.ofHours(2));
        JwtClaimsSet expired = JwtClaimsSet.builder().issuer("qaryati").subject("5")
                .issuedAt(past).expiresAt(past.plusSeconds(60))
                .claim("roles", List.of("ADMIN")).claim("permissions", List.of("USER_MANAGE")).build();
        String expiredToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expired)).getTokenValue();

        mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    // ---------- refresh tokens ----------

    @Test
    void refreshRotatesTheTokenAndReuseOfTheOldOneKillsTheWholeSession() throws Exception {
        String email = uniqueEmail();
        register(email);
        Tokens first = login(email);

        String second = refresh(first.refresh())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String secondRefresh = JsonPath.read(second, "$.refreshToken");
        assertThat(secondRefresh).isNotEqualTo(first.refresh());

        refresh(first.refresh()).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        // reuse detection: even the newest token of that session is now revoked
        refresh(secondRefresh).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        String email = uniqueEmail();
        register(email);
        Tokens tokens = login(email);

        mvc.perform(post("/api/v1/auth/logout").contentType(JSON)
                        .content("{\"refreshToken\":\"%s\"}".formatted(tokens.refresh())))
                .andExpect(status().isNoContent());

        refresh(tokens.refresh()).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredRefreshTokenIsRejected() throws Exception {
        String email = uniqueEmail();
        register(email);
        Tokens tokens = login(email);

        RefreshToken stored = refreshTokens.findByTokenHash(RefreshTokenService.hash(tokens.refresh())).orElseThrow();
        stored.setExpiresAt(LocalDateTime.now().minusDays(1));
        refreshTokens.save(stored);

        refresh(tokens.refresh()).andExpect(status().isUnauthorized());
    }

    // ---------- account status & user administration ----------

    @Test
    void disabledAccountCannotLoginOrRefresh() throws Exception {
        String adminEmail = createAdmin();
        String adminToken = login(adminEmail).access();

        String targetEmail = uniqueEmail();
        long targetId = ((Number) JsonPath.read(register(targetEmail), "$.id")).longValue();
        Tokens target = login(targetEmail);

        mvc.perform(patch("/api/v1/users/" + targetId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(JSON).content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));

        mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body(targetEmail, PASSWORD)))
                .andExpect(status().isUnauthorized());
        refresh(target.refresh()).andExpect(status().isUnauthorized());
    }

    @Test
    void nonAdminsCannotManageUsersOrRolesAndAdminsCannotChangeThemselves() throws Exception {
        String contributorEmail = uniqueEmail();
        long contributorId = ((Number) JsonPath.read(register(contributorEmail), "$.id")).longValue();
        String contributorToken = login(contributorEmail).access();

        // a contributor cannot promote himself to ADMIN
        mvc.perform(put("/api/v1/users/" + contributorId + "/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + contributorToken)
                        .contentType(JSON).content("{\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + contributorToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer " + contributorToken))
                .andExpect(status().isForbidden());

        // an admin can promote someone else, but not change his own roles
        String adminEmail = createAdmin();
        long adminId = users.findByEmail(adminEmail).orElseThrow().getId();
        String adminToken = login(adminEmail).access();

        mvc.perform(put("/api/v1/users/" + contributorId + "/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(JSON).content("{\"roles\":[\"EDITOR\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("EDITOR"));
        mvc.perform(put("/api/v1/users/" + adminId + "/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(JSON).content("{\"roles\":[\"CONTRIBUTOR\"]}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/users/" + contributorId + "/roles")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(JSON).content("{\"roles\":[\"SUPERUSER\"]}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- secrets in logs ----------

    @Test
    void passwordsAndTokensNeverAppearInTheLogs(CapturedOutput output) throws Exception {
        String email = uniqueEmail();
        register(email);
        Tokens tokens = login(email);
        refresh(tokens.refresh());
        mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body(email, "WrongPass1")));

        assertThat(output.getAll())
                .doesNotContain(PASSWORD)
                .doesNotContain("WrongPass1")
                .doesNotContain(tokens.access())
                .doesNotContain(tokens.refresh());
    }

    // ---------- helpers ----------

    private record Tokens(String access, String refresh) {
    }

    private static String uniqueEmail() {
        return "user" + System.nanoTime() + "@example.com";
    }

    private static String body(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }

    private String register(String email) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(JSON).content(body(email, PASSWORD)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private Tokens login(String email) throws Exception {
        String json = mvc.perform(post("/api/v1/auth/login").contentType(JSON).content(body(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Tokens(JsonPath.read(json, "$.accessToken"), JsonPath.read(json, "$.refreshToken"));
    }

    private org.springframework.test.web.servlet.ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").contentType(JSON)
                .content("{\"refreshToken\":\"%s\"}".formatted(refreshToken)));
    }

    private String createAdmin() {
        String email = uniqueEmail();
        Role admin = roles.findByName(Role.ADMIN).orElseThrow();
        users.save(new AppUser(email, encoder.encode(PASSWORD), Set.of(admin)));
        return email;
    }
}