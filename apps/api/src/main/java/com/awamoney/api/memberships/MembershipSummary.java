// Read-only membership projection shared with organizations and downstream modules.
package com.awamoney.api.memberships;

import java.util.UUID;

/**
 * Read-only membership projection exposed across module boundaries.
 */
public record MembershipSummary(
    UUID membershipId,
    UUID organizationId,
    UUID userId,
    OrganizationRole role,
    MembershipStatus status
) {
}
