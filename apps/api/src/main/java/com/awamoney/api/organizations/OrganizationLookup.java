// Public query boundary allowing downstream modules to look up organization metadata.
package com.awamoney.api.organizations;

import java.util.Optional;
import java.util.UUID;

/**
 * Public query contract allowing downstream modules to resolve organization metadata.
 */
public interface OrganizationLookup {

    Optional<OrganizationSummary> findById(UUID organizationId);
}
