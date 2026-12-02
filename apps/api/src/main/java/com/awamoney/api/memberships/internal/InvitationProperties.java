// Typed @ConfigurationProperties for invitation TTL and local dev token exposure.
package com.awamoney.api.memberships.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.invitations")
record InvitationProperties(
    long ttlSeconds,
    boolean exposeLocalInviteToken
) {
}
