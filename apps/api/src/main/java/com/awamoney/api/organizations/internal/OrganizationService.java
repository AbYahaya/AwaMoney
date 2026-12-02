// Organization service coordinating org creation, slug generation, and membership authorization.
package com.awamoney.api.organizations.internal;

import com.awamoney.api.identity.AuthenticatedUser;
import com.awamoney.api.identity.CurrentUser;
import com.awamoney.api.memberships.MembershipQueries;
import com.awamoney.api.memberships.MembershipService;
import com.awamoney.api.memberships.MembershipSummary;
import com.awamoney.api.memberships.OrganizationRole;
import com.awamoney.api.organizations.OrganizationLookup;
import com.awamoney.api.organizations.OrganizationSummary;
import com.awamoney.api.shared.error.BadRequestException;
import com.awamoney.api.shared.error.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
class OrganizationService implements OrganizationLookup {

    private static final Set<OrganizationRole> ADMIN_ROLES = Set.of(OrganizationRole.OWNER, OrganizationRole.ADMIN);
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private final OrganizationRepository organizationRepository;
    private final CurrentUser currentUser;
    private final MembershipService membershipService;
    private final MembershipQueries membershipQueries;

    OrganizationService(
        OrganizationRepository organizationRepository,
        CurrentUser currentUser,
        MembershipService membershipService,
        MembershipQueries membershipQueries
    ) {
        this.organizationRepository = organizationRepository;
        this.currentUser = currentUser;
        this.membershipService = membershipService;
        this.membershipQueries = membershipQueries;
    }

    @Transactional
    OrganizationView createOrganization(String name, String description, String defaultCurrency) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        String trimmedName = name.trim();
        String normalizedCurrency = normalizeCurrency(defaultCurrency == null ? "NGN" : defaultCurrency);
        String slug = generateUniqueSlug(trimmedName);

        OrganizationEntity saved = organizationRepository.save(new OrganizationEntity(
            UUID.randomUUID(),
            trimmedName,
            slug,
            description != null ? description.trim() : null,
            normalizedCurrency,
            caller.userId()
        ));

        MembershipSummary ownerMembership = membershipService.grantInitialOwner(saved.getId(), caller.userId());
        return OrganizationView.from(saved, ownerMembership.role());
    }

    @Transactional(readOnly = true)
    List<OrganizationView> listMyOrganizations() {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        List<MembershipSummary> memberships = membershipQueries.findActiveMembershipsForUser(caller.userId());
        if (memberships.isEmpty()) {
            return List.of();
        }

        Map<UUID, OrganizationRole> rolesByOrg = memberships.stream()
            .collect(Collectors.toMap(MembershipSummary::organizationId, MembershipSummary::role));

        return organizationRepository.findAllById(rolesByOrg.keySet()).stream()
            .map(org -> OrganizationView.from(org, rolesByOrg.get(org.getId())))
            .sorted((a, b) -> a.createdAt().compareTo(b.createdAt()))
            .toList();
    }

    @Transactional(readOnly = true)
    OrganizationView getOrganization(UUID organizationId) {
        AuthenticatedUser caller = currentUser.requireAuthenticated();
        MembershipSummary membership = membershipQueries.requireActiveMember(organizationId, caller.userId());
        OrganizationEntity organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("Organization not found."));
        return OrganizationView.from(organization, membership.role());
    }

    @Transactional
    OrganizationView updateOrganization(
        UUID organizationId,
        String name,
        String description,
        String defaultCurrency
    ) {
        if (name == null && description == null && defaultCurrency == null) {
            throw new BadRequestException("EMPTY_UPDATE", "At least one organization field must be provided.");
        }

        AuthenticatedUser caller = currentUser.requireAuthenticated();
        MembershipSummary membership = membershipQueries.requireAnyActiveRole(
            organizationId,
            caller.userId(),
            ADMIN_ROLES
        );

        OrganizationEntity organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("Organization not found."));

        String nextName = name != null ? name.trim() : null;
        if (nextName != null && nextName.length() < 2) {
            throw new BadRequestException("INVALID_NAME", "Organization name must be at least 2 characters.");
        }
        String nextDescription = description != null ? description.trim() : null;
        String nextCurrency = defaultCurrency != null ? normalizeCurrency(defaultCurrency) : null;

        organization.update(nextName, nextDescription, nextCurrency);
        return OrganizationView.from(organization, membership.role());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrganizationSummary> findById(UUID organizationId) {
        return organizationRepository.findById(organizationId)
            .map(org -> new OrganizationSummary(org.getId(), org.getName(), org.getSlug(), org.getDefaultCurrency()));
    }

    private String generateUniqueSlug(String name) {
        String base = NON_ALNUM.matcher(name.toLowerCase(Locale.ROOT)).replaceAll("-")
            .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) {
            base = "org";
        }
        if (base.length() > 140) {
            base = base.substring(0, 140);
        }
        String candidate = base;
        while (organizationRepository.existsBySlug(candidate)) {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            candidate = base + "-" + suffix;
        }
        return candidate;
    }

    private static String normalizeCurrency(String rawCurrency) {
        String normalized = rawCurrency.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("^[A-Z]{3}$")) {
            throw new BadRequestException("INVALID_CURRENCY", "Currency must be a 3-letter ISO-4217 code.");
        }
        return normalized;
    }

    record OrganizationView(
        UUID organizationId,
        String name,
        String slug,
        String description,
        String defaultCurrency,
        OrganizationRole currentUserRole,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
    ) {
        static OrganizationView from(OrganizationEntity entity, OrganizationRole role) {
            return new OrganizationView(
                entity.getId(),
                entity.getName(),
                entity.getSlug(),
                entity.getDescription(),
                entity.getDefaultCurrency(),
                role,
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
            );
        }
    }
}
