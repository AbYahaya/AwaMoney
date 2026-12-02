// JPA entity mapping user-to-organization roles and statuses to organization_memberships.
package com.awamoney.api.memberships.internal;

import com.awamoney.api.memberships.MembershipStatus;
import com.awamoney.api.memberships.OrganizationRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "organization_memberships")
class OrganizationMembershipEntity {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrganizationRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MembershipStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected OrganizationMembershipEntity() {
    }

    OrganizationMembershipEntity(
        UUID id,
        UUID organizationId,
        UUID userId,
        OrganizationRole role,
        MembershipStatus status
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.userId = userId;
        this.role = role;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    UUID getId() {
        return id;
    }

    UUID getOrganizationId() {
        return organizationId;
    }

    UUID getUserId() {
        return userId;
    }

    OrganizationRole getRole() {
        return role;
    }

    MembershipStatus getStatus() {
        return status;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    void updateRole(OrganizationRole role) {
        this.role = role;
    }

    void updateStatus(MembershipStatus status) {
        this.status = status;
    }
}
