// REST controller exposing /api/v1/auth endpoints for registration, login, logout, /me, and recovery.
package com.awamoney.api.identity.internal;

import com.awamoney.api.identity.AuthProvider;
import com.awamoney.api.identity.AuthenticatedUser;
import com.awamoney.api.identity.CurrentUser;
import com.awamoney.api.identity.UserStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

/**
 * Local authentication and account-recovery REST endpoints backed by AuthProvider and CurrentUser.
 */
@RestController
@RequestMapping(path = "/api/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Authentication", description = "Registration, login, session, and account recovery endpoints")
class AuthController {

    private final AuthProvider authProvider;
    private final CurrentUser currentUser;
    private final AuthProperties authProperties;

    AuthController(AuthProvider authProvider, CurrentUser currentUser, AuthProperties authProperties) {
        this.authProvider = authProvider;
        this.currentUser = currentUser;
        this.authProperties = authProperties;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user account")
    AuthResponse register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        AuthProvider.AuthSession session = authProvider.register(
            new AuthProvider.RegisterCommand(request.email(), request.fullName(), request.password())
        );
        attachSessionCookie(response, session.accessToken(), authProperties.tokenTtlSeconds());
        return AuthResponse.from(session);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password")
    AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthProvider.AuthSession session = authProvider.login(
            new AuthProvider.LoginCommand(request.email(), request.password())
        );
        attachSessionCookie(response, session.accessToken(), authProperties.tokenTtlSeconds());
        return AuthResponse.from(session);
    }

    @PostMapping("/logout")
    @Operation(summary = "Clear the active session cookie")
    MessageResponse logout(HttpServletResponse response) {
        attachSessionCookie(response, "", 0);
        return new MessageResponse("Logged out.");
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user")
    UserResponse me() {
        return UserResponse.from(currentUser.requireAuthenticated());
    }

    @PostMapping("/password-reset/request")
    @Operation(summary = "Initiate local account recovery")
    PasswordResetRequestResponse requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        AuthProvider.PasswordResetInitiation initiation = authProvider.requestPasswordReset(request.email());
        return new PasswordResetRequestResponse(
            initiation.accepted(),
            "If an active account matches that email, recovery instructions have been issued.",
            initiation.localRecoveryToken()
        );
    }

    @PostMapping("/password-reset/confirm")
    @Operation(summary = "Complete account recovery using a password reset token")
    MessageResponse confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
        authProvider.confirmPasswordReset(request.token(), request.newPassword());
        return new MessageResponse("Password has been updated.");
    }

    private void attachSessionCookie(HttpServletResponse response, String token, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(authProperties.cookieName(), token)
            .httpOnly(true)
            .secure(authProperties.cookieSecure())
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ofSeconds(maxAgeSeconds))
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 2, max = 150) String fullName,
        @NotBlank @Size(min = 8, max = 128) String password
    ) {
    }

    record LoginRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 128) String password
    ) {
    }

    record PasswordResetRequest(
        @NotBlank @Email @Size(max = 255) String email
    ) {
    }

    record PasswordResetConfirmRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    record UserResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UserStatus status
    ) {
        static UserResponse from(AuthenticatedUser user) {
            return new UserResponse(user.userId(), user.email(), user.fullName(), user.status());
        }
    }

    record AuthResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UserResponse user,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String accessToken
    ) {
        static AuthResponse from(AuthProvider.AuthSession session) {
            return new AuthResponse(UserResponse.from(session.user()), session.accessToken());
        }
    }

    record PasswordResetRequestResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean accepted,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String message,
        @Schema(description = "Exposed only in local profile for dev/testing without SMTP") String localRecoveryToken
    ) {
    }

    record MessageResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String message
    ) {
    }
}
