package com.qaryati.security.api;

import com.qaryati.security.application.AuthService;
import com.qaryati.security.application.AuthenticatedUser;
import com.qaryati.security.domain.AppUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Register an account",
            description = "Creates a new account. The password must be 8 to 72 characters and contain "
                    + "at least one letter and one digit. Public endpoint. A role cannot be requested here.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Account created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid email or password"),
            @ApiResponse(responseCode = "409", description = "Email is already registered")
    })
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        AppUser created = authService.register(request.email(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(created));
    }

    @Operation(summary = "Log in",
            description = "Authenticates with email and password and returns an access token "
                    + "and a refresh token. Public endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Logged in successfully"),
            @ApiResponse(responseCode = "400", description = "Missing email or password"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return toResponse(authService.login(request.email(), request.password()));
    }

    @Operation(summary = "Refresh tokens",
            description = "Exchanges a valid refresh token for a new access token and refresh token. "
                    + "Public endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens refreshed successfully"),
            @ApiResponse(responseCode = "400", description = "Missing refresh token"),
            @ApiResponse(responseCode = "401", description = "Refresh token is invalid or expired")
    })
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return toResponse(authService.refresh(request.refreshToken()));
    }

    @Operation(summary = "Log out",
            description = "Invalidates the given refresh token. Public endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Logged out successfully"),
            @ApiResponse(responseCode = "400", description = "Missing refresh token")
    })
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
    }

    @Operation(summary = "Get the current user",
            description = "Returns the id, email, roles and permissions of the authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current user retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Not authenticated")
    })
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public MeResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return new MeResponse(user.id(), user.email(), user.roles(), user.permissions());
    }

    private AuthResponse toResponse(AuthService.Session session) {
        long accessTtl = Duration.between(Instant.now(), session.accessToken().expiresAt()).toSeconds();
        long refreshTtl = Duration.between(LocalDateTime.now(), session.refreshToken().expiresAt()).toSeconds();
        return new AuthResponse(session.accessToken().value(), session.refreshToken().value(), "Bearer",
                accessTtl, refreshTtl, UserResponse.from(session.user()));
    }

    // Deliberately no "role" field: unknown JSON properties are ignored, so nobody can ask for ADMIN.
    public record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,

            // 72 = BCrypt's maximum input length
            @NotBlank @Size(min = 8, max = 72)
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                    message = "Password must contain at least one letter and one digit")
            String password) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank @Size(max = 200) String refreshToken) {
    }

    public record AuthResponse(String accessToken, String refreshToken, String tokenType,
                               long accessTokenExpiresInSeconds, long refreshTokenExpiresInSeconds,
                               UserResponse user) {
    }

    public record MeResponse(Long id, String email, Set<String> roles, Set<String> permissions) {
    }
}