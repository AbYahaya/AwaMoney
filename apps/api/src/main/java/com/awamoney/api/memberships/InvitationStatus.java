// Lifecycle states for organization invitations (PENDING, ACCEPTED, REVOKED, EXPIRED).
package com.awamoney.api.memberships;

/**
 * Lifecycle status of an organization invitation.
 */
public enum InvitationStatus {
    PENDING,
    ACCEPTED,
    REVOKED,
    EXPIRED
}
