// Read-only user summary DTO shared across module boundaries.
package com.awamoney.api.identity;

import java.util.UUID;

/**
 * Read-only user projection shared with downstream modules such as memberships.
 */
public record UserSummary(
    UUID userId,
    String email,
    String fullName,
    UserStatus status
) {
}
