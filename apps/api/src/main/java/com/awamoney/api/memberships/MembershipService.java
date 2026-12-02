// Public command boundary for provisioning initial organization ownership.
package com.awamoney.api.memberships;

import java.util.UUID;

/**
 * Cross-module command boundary for provisioning initial organization ownership.
 */
public interface MembershipService {

    MembershipSummary grantInitialOwner(UUID organizationId, UUID userId);
}
