// Spring Data JPA repository for organizations and slug uniqueness checks.
package com.awamoney.api.organizations.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface OrganizationRepository extends JpaRepository<OrganizationEntity, UUID> {

    boolean existsBySlug(String slug);
}
