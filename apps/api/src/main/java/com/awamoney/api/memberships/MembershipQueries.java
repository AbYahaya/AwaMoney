// Public authorization boundary for verifying active organization membership and roles.
package com.awamoney.api.memberships;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Authorization and membership query boundary used by organizations, funds, withdrawals, and reporting.
 */
public interface MembershipQueries {

    List<MembershipSummary> findActiveMembershipsForUser(UUID userId);

    MembershipSummary requireActiveMember(UUID organizationId, UUID userId);

    MembershipSummary requireAnyActiveRole(UUID organizationId, UUID userId, Set<OrganizationRole> allowedRoles);
}
