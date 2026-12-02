// Public query interface allowing other modules to resolve user summaries by ID or email.
package com.awamoney.api.identity;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Public query contract allowing other modules to resolve user summaries without touching identity repositories.
 */
public interface UserLookup {

    Optional<UserSummary> findById(UUID userId);

    Optional<UserSummary> findByEmail(String email);

    Map<UUID, UserSummary> findByIds(Collection<UUID> userIds);
}
