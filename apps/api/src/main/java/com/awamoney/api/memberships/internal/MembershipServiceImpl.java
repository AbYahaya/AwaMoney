// Membership and invitation service enforcing email binding, privilege guards, and last-owner rules.
package com.awamoney.api.memberships.internal;

import com.awamoney.api.identity.AuthenticatedUser;
import com.awamoney.api.identity.CurrentUser;
import com.awamoney.api.identity.UserLookup;
import com.awamoney.api.identity.UserSummary;
import com.awamoney.api.memberships.InvitationStatus;
import com.awamoney.api.memberships.MembershipQueries;
import com.awamoney.api.memberships.MembershipService;
import com.awamoney.api.memberships.MembershipStatus;
import com.awamoney.api.memberships.MembershipSummary;
import com.awamoney.api.memberships.OrganizationRole;
import com.awamoney.api.shared.error.BadRequestException;
import com.awamoney.api.shared.error.ConflictException;
import com.awamoney.api.shared.error.ForbiddenException;
import com.awamoney.api.shared.error.ResourceNotFoundException;
import com.awamoney.api.shared.security.OpaqueTokens;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
class MembershipServiceImpl implements MembershipService, MembershipQueries {

    private static final Set<OrganizationRole> ADMIN_ROLES = Set.of(OrganizationRole.OWNER, OrganizationRole.ADMIN);

    private final OrganizationMembershipRepository membershipRepository;
    private final InvitationRepository invitationRepository;
    private final CurrentUser currentUser;
    private final UserLookup userLookup;
    private final InvitationProperties invitationProperties;

    MembershipServiceImpl(
        OrganizationMembershipRepository membershipRepository,
        InvitationRepository invitationRepository,
        CurrentUser currentUser,
        UserLookup userLookup,
        InvitationProperties invitationProperties
    ) {
        this.membershipRepository = membershipRepository;
        this.invitationRepository = invitationRepository;
        this.currentUser = currentUser;
        this.userLookup = userLookup;
        this.invitationProperties = invitationProperties;
    }

    @Override
    @Transactional
    public MembershipSummary grantInitialOwner(UUID organizationId, UUID userId) {
        OrganizationMembershipEntity saved = membershipRepository.save(new OrganizationMembershipEntity(
            UUID.randomUUID(),
            organizationId,
            userId,
            OrganizationRole.OWNER,
            MembershipStatus.ACTIVE
        ));
        return toSummary(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipSummary> findActiveMembershipsForUser(UUID userId) {
        return membershipRepository.findAllByUserIdAndStatus(userId, MembershipStatus.ACTIVE).stream()
            .map(MembershipServiceImpl::toSummary)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipSummary requireActiveMember(UUID organizationId, UUID userId) {
        OrganizationMembershipEntity membership = membershipRepository
            .findByOrganizationIdAndUserId(organizationId, userId)
            .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
            .orElseThrow(() -> new ForbiddenException("You are not an active member of this organization."));
        return toSummary(membership);
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipSummary requireAnyActiveRole(
        UUID organizationId,
        UUID userId,
        Set<OrganizationRole> allowedRoles
    ) {
        MembershipSummary membership = requireActiveMember(organizationId, userId);
        if (!allowedRoles.contains(membership.role())) {
            throw new ForbiddenException("Your organization role does not allow this action.");
        }
        return membership;
    }

    @Transactional
    InvitationResult createInvitation(UUID organizationId, String email, OrganizationRole role) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        MembershipSummary callerMembership = requireAnyActiveRole(organizationId, caller.userId(), ADMIN_ROLES);

        if (role == OrganizationRole.OWNER && callerMembership.role() != OrganizationRole.OWNER) {
            throw new ForbiddenException("Only an organization OWNER can invite another OWNER.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Optional<UserSummary> existingUser = userLookup.findByEmail(normalizedEmail);
        if (existingUser.isPresent()) {
            Optional<OrganizationMembershipEntity> existingMembership = membershipRepository
                .findByOrganizationIdAndUserId(organizationId, existingUser.get().userId());
            if (existingMembership.isPresent() && existingMembership.get().getStatus() == MembershipStatus.ACTIVE) {
                throw new ConflictException("ALREADY_A_MEMBER", "This user is already an active member of the organization.");
            }
        }

        Optional<InvitationEntity> existingPending = invitationRepository
            .findFirstByOrganizationIdAndEmailAndStatus(organizationId, normalizedEmail, InvitationStatus.PENDING);
        if (existingPending.isPresent()) {
            InvitationEntity pending = existingPending.get();
            if (pending.getExpiresAt().isAfter(Instant.now())) {
                throw new ConflictException("PENDING_INVITATION_EXISTS", "A pending invitation already exists for this email.");
            }
            pending.markExpired();
        }

        String rawToken = OpaqueTokens.generateToken();
        String tokenHash = OpaqueTokens.sha256Hex(rawToken);
        Instant expiresAt = Instant.now().plusSeconds(invitationProperties.ttlSeconds());

        InvitationEntity saved = invitationRepository.save(new InvitationEntity(
            UUID.randomUUID(),
            organizationId,
            normalizedEmail,
            role,
            tokenHash,
            InvitationStatus.PENDING,
            caller.userId(),
            expiresAt
        ));

        String exposedToken = invitationProperties.exposeLocalInviteToken() ? rawToken : null;
        return new InvitationResult(saved, exposedToken);
    }

    @Transactional(readOnly = true)
    List<InvitationEntity> listInvitations(UUID organizationId) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        requireAnyActiveRole(organizationId, caller.userId(), ADMIN_ROLES);
        return invitationRepository.findAllByOrganizationIdOrderByCreatedAtDesc(organizationId);
    }

    @Transactional
    InvitationEntity revokeInvitation(UUID organizationId, UUID invitationId) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        requireAnyActiveRole(organizationId, caller.userId(), ADMIN_ROLES);

        InvitationEntity invitation = invitationRepository.findByIdAndOrganizationId(invitationId, organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("Invitation not found."));
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BadRequestException("INVITATION_NOT_PENDING", "Only pending invitations can be revoked.");
        }
        invitation.markRevoked();
        return invitation;
    }

    @Transactional
    MembershipSummary acceptInvitation(String rawToken) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        String tokenHash = OpaqueTokens.sha256Hex(rawToken.trim());

        InvitationEntity invitation = invitationRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BadRequestException("INVALID_INVITATION_TOKEN", "Invitation token is invalid."));

        Instant now = Instant.now();
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BadRequestException("INVITATION_NOT_PENDING", "Invitation is no longer pending.");
        }
        if (invitation.getExpiresAt().isBefore(now)) {
            invitation.markExpired();
            throw new BadRequestException("INVITATION_EXPIRED", "Invitation has expired.");
        }
        if (!invitation.getEmail().equalsIgnoreCase(caller.email())) {
            throw new ForbiddenException("This invitation was issued for a different email address.");
        }

        OrganizationMembershipEntity membership = membershipRepository
            .findByOrganizationIdAndUserId(invitation.getOrganizationId(), caller.userId())
            .map(existing -> {
                if (existing.getStatus() == MembershipStatus.ACTIVE) {
                    throw new ConflictException("ALREADY_A_MEMBER", "You are already an active member of this organization.");
                }
                existing.updateRole(invitation.getRole());
                existing.updateStatus(MembershipStatus.ACTIVE);
                return existing;
            })
            .orElseGet(() -> membershipRepository.save(new OrganizationMembershipEntity(
                UUID.randomUUID(),
                invitation.getOrganizationId(),
                caller.userId(),
                invitation.getRole(),
                MembershipStatus.ACTIVE
            )));

        invitation.markAccepted(caller.userId(), now);
        return toSummary(membership);
    }

    @Transactional(readOnly = true)
    List<MemberDetail> listMembers(UUID organizationId) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        requireActiveMember(organizationId, caller.userId());

        List<OrganizationMembershipEntity> memberships = membershipRepository
            .findAllByOrganizationIdOrderByCreatedAtAsc(organizationId);
        List<UUID> userIds = memberships.stream()
            .map(OrganizationMembershipEntity::getUserId)
            .toList();
        Map<UUID, UserSummary> usersById = userLookup.findByIds(userIds);

        return memberships.stream()
            .map(m -> {
                UserSummary user = usersById.get(m.getUserId());
                return new MemberDetail(
                    m.getId(),
                    m.getOrganizationId(),
                    m.getUserId(),
                    user != null ? user.email() : "unknown",
                    user != null ? user.fullName() : "Unknown User",
                    m.getRole(),
                    m.getStatus(),
                    m.getCreatedAt()
                );
            })
            .toList();
    }

    @Transactional
    MemberDetail updateMembership(UUID membershipId, OrganizationRole newRole, MembershipStatus newStatus) {
        if (newRole == null && newStatus == null) {
            throw new BadRequestException("EMPTY_UPDATE", "At least one of role or status must be provided.");
        }

        AuthenticatedUser caller = currentUser.requireAuthenticated();
        OrganizationMembershipEntity target = membershipRepository.findById(membershipId)
            .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        MembershipSummary callerMembership = requireAnyActiveRole(
            target.getOrganizationId(),
            caller.userId(),
            ADMIN_ROLES
        );

        boolean touchesOwnerRole = target.getRole() == OrganizationRole.OWNER || newRole == OrganizationRole.OWNER;
        if (touchesOwnerRole && callerMembership.role() != OrganizationRole.OWNER) {
            throw new ForbiddenException("Only an organization OWNER can assign or modify OWNER memberships.");
        }

        OrganizationRole effectiveRole = newRole != null ? newRole : target.getRole();
        MembershipStatus effectiveStatus = newStatus != null ? newStatus : target.getStatus();

        boolean leavingActiveOwner = target.getRole() == OrganizationRole.OWNER
            && target.getStatus() == MembershipStatus.ACTIVE
            && (effectiveRole != OrganizationRole.OWNER || effectiveStatus != MembershipStatus.ACTIVE);

        if (leavingActiveOwner) {
            long activeOwners = membershipRepository.countByOrganizationIdAndRoleAndStatus(
                target.getOrganizationId(),
                OrganizationRole.OWNER,
                MembershipStatus.ACTIVE
            );
            if (activeOwners <= 1) {
                throw new BadRequestException(
                    "LAST_OWNER_REQUIRED",
                    "An organization must retain at least one active OWNER."
                );
            }
        }

        target.updateRole(effectiveRole);
        target.updateStatus(effectiveStatus);

        UserSummary user = userLookup.findById(target.getUserId()).orElse(null);
        return new MemberDetail(
            target.getId(),
            target.getOrganizationId(),
            target.getUserId(),
            user != null ? user.email() : "unknown",
            user != null ? user.fullName() : "Unknown User",
            target.getRole(),
            target.getStatus(),
            target.getCreatedAt()
        );
    }

    private static MembershipSummary toSummary(OrganizationMembershipEntity entity) {
        return new MembershipSummary(
            entity.getId(),
            entity.getOrganizationId(),
            entity.getUserId(),
            entity.getRole(),
            entity.getStatus()
        );
    }

    record InvitationResult(InvitationEntity invitation, String localInviteToken) {
    }

    record MemberDetail(
        UUID membershipId,
        UUID organizationId,
        UUID userId,
        String email,
        String fullName,
        OrganizationRole role,
        MembershipStatus status,
        Instant joinedAt
    ) {
    }
}
