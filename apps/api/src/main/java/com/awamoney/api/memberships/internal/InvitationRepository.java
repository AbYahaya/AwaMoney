// Spring Data JPA repository for organization invitations.
package com.awamoney.api.memberships.internal;

import com.awamoney.api.memberships.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface InvitationRepository extends JpaRepository<InvitationEntity, UUID> {

    Optional<InvitationEntity> findByTokenHash(String tokenHash);

    Optional<InvitationEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<InvitationEntity> findAllByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    Optional<InvitationEntity> findFirstByOrganizationIdAndEmailAndStatus(
        UUID organizationId,
        String email,
        InvitationStatus status
    );
}
