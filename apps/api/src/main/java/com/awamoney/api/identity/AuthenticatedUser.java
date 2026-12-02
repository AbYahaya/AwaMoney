// Immutable projection of the currently authenticated AwaMoney user.
package com.awamoney.api.identity;

import java.util.UUID;

/**
 * Identity view of the currently authenticated caller.
 */
public record AuthenticatedUser(
    UUID userId,
    String email,
    String fullName,
    UserStatus status
) {
}
