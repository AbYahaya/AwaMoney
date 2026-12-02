// Typed @ConfigurationProperties for JWT secret, TTL, cookie settings, and recovery tokens.
package com.awamoney.api.identity.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for local authentication, token signing, and account recovery.
 */
@ConfigurationProperties(prefix = "app.auth")
record AuthProperties(
    String tokenSecret,
    long tokenTtlSeconds,
    String cookieName,
    boolean cookieSecure,
    long passwordResetTtlSeconds,
    boolean exposeLocalRecoveryToken
) {
}
