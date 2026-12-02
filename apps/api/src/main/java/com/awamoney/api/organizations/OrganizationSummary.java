// Read-only organization summary DTO shared across modules.
package com.awamoney.api.organizations;

import java.util.UUID;

/**
 * Read-only organization summary shared with downstream modules such as funds and reporting.
 */
public record OrganizationSummary(
    UUID organizationId,
    String name,
    String slug,
    String defaultCurrency
) {
}
