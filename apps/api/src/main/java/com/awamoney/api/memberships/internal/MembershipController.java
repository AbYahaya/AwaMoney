// REST controller for issuing/revoking/accepting invitations and managing member roles.
package com.awamoney.api.memberships.internal;

import com.awamoney.api.memberships.InvitationStatus;
import com.awamoney.api.memberships.MembershipStatus;
import com.awamoney.api.memberships.MembershipSummary;
import com.awamoney.api.memberships.OrganizationRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for organization invitations, membership listings, and role/status management.
 */
@RestController
@RequestMapping(path = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Memberships", description = "Organization invitations, memberships, and role management")
class MembershipController {

    private final MembershipServiceImpl membershipService;

    MembershipController(MembershipServiceImpl membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping("/organizations/{organizationId}/invites")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Invite a user to join an organization")
    InvitationResponse createInvite(
        @PathVariable UUID organizationId,
        @Valid @RequestBody CreateInviteRequest request
    ) {
        MembershipServiceImpl.InvitationResult result = membershipService.createInvitation(
            organizationId,
            request.email(),
            request.role()
        );
        return InvitationResponse.from(result.invitation(), result.localInviteToken());
    }

    @GetMapping("/organizations/{organizationId}/invites")
    @Operation(summary = "List invitations for an organization")
    List<InvitationResponse> listInvites(@PathVariable UUID organizationId) {
        return membershipService.listInvitations(organizationId).stream()
            .map(inv -> InvitationResponse.from(inv, null))
            .toList();
    }

    @PostMapping("/organizations/{organizationId}/invites/{invitationId}/revoke")
    @Operation(summary = "Revoke a pending organization invitation")
    InvitationResponse revokeInvite(
        @PathVariable UUID organizationId,
        @PathVariable UUID invitationId
    ) {
        return InvitationResponse.from(membershipService.revokeInvitation(organizationId, invitationId), null);
    }

    @PostMapping("/invitations/accept")
    @Operation(summary = "Accept an organization invitation using its token")
    MembershipResponse acceptInvite(@Valid @RequestBody AcceptInviteRequest request) {
        MembershipSummary accepted = membershipService.acceptInvitation(request.token());
        return new MembershipResponse(
            accepted.membershipId(),
            accepted.organizationId(),
            accepted.userId(),
            accepted.role(),
            accepted.status()
        );
    }

    @GetMapping("/organizations/{organizationId}/members")
    @Operation(summary = "List members of an organization")
    List<MemberResponse> listMembers(@PathVariable UUID organizationId) {
        return membershipService.listMembers(organizationId).stream()
            .map(MemberResponse::from)
            .toList();
    }

    @PatchMapping("/memberships/{membershipId}")
    @Operation(summary = "Update a member's organization role or status")
    MemberResponse updateMembership(
        @PathVariable UUID membershipId,
        @Valid @RequestBody UpdateMembershipRequest request
    ) {
        return MemberResponse.from(
            membershipService.updateMembership(membershipId, request.role(), request.status())
        );
    }

    record CreateInviteRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull OrganizationRole role
    ) {
    }

    record AcceptInviteRequest(
        @NotBlank String token
    ) {
    }

    record UpdateMembershipRequest(
        OrganizationRole role,
        MembershipStatus status
    ) {
    }

    record InvitationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID invitationId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID organizationId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) OrganizationRole role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) InvitationStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant expiresAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        @Schema(description = "Exposed only in local profile for dev/testing without email delivery") String localInviteToken
    ) {
        static InvitationResponse from(InvitationEntity entity, String localInviteToken) {
            return new InvitationResponse(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getEmail(),
                entity.getRole(),
                entity.getStatus(),
                entity.getExpiresAt(),
                entity.getCreatedAt(),
                localInviteToken
            );
        }
    }

    record MembershipResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID membershipId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID organizationId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) OrganizationRole role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MembershipStatus status
    ) {
    }

    record MemberResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID membershipId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID organizationId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) OrganizationRole role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MembershipStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant joinedAt
    ) {
        static MemberResponse from(MembershipServiceImpl.MemberDetail detail) {
            return new MemberResponse(
                detail.membershipId(),
                detail.organizationId(),
                detail.userId(),
                detail.email(),
                detail.fullName(),
                detail.role(),
                detail.status(),
                detail.joinedAt()
            );
        }
    }
}
