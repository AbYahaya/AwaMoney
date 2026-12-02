// Spring Data JPA repository for organization memberships and owner counts.
package com.awamoney.api.memberships.internal;

import com.awamoney.api.memberships.MembershipStatus;
import com.awamoney.api.memberships.OrganizationRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface OrganizationMembershipRepository extends JpaRepository<OrganizationMembershipEntity, UUID> {

    List<OrganizationMembershipEntity> findAllByUserIdAndStatus(UUID userId, MembershipStatus status);

    List<OrganizationMembershipEntity> findAllByOrganizationIdOrderByCreatedAtAsc(UUID organizationId);

    Optional<OrganizationMembershipEntity> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    long countByOrganizationIdAndRoleAndStatus(UUID organizationId, OrganizationRole role, MembershipStatus status);
}
