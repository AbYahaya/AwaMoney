// Public identity module boundary for registration, login, and password recovery.
package com.awamoney.api.identity;

/**
 * Boundary for local or future external authentication operations.
 */
public interface AuthProvider {

    AuthSession register(RegisterCommand command);

    AuthSession login(LoginCommand command);

    PasswordResetInitiation requestPasswordReset(String email);

    void confirmPasswordReset(String rawToken, String newPassword);

    record RegisterCommand(String email, String fullName, String password) {
    }

    record LoginCommand(String email, String password) {
    }

    record AuthSession(AuthenticatedUser user, String accessToken) {
    }

    record PasswordResetInitiation(boolean accepted, String localRecoveryToken) {
    }
}
