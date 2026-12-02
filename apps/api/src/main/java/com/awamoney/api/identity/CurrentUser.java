// Public boundary for resolving the caller's AuthenticatedUser from the active request.
package com.awamoney.api.identity;

import java.util.Optional;

/**
 * Boundary for resolving the authenticated user of the current request without coupling to the auth mechanism.
 */
public interface CurrentUser {

    Optional<AuthenticatedUser> currentUser();

    AuthenticatedUser requireAuthenticated();
}
