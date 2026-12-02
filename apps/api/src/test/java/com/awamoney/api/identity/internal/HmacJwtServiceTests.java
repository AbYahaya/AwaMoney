// Unit tests for HS256 JWT issuance, tamper detection, expiration, and secret validation.
package com.awamoney.api.identity.internal;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HmacJwtServiceTests {

    private static final String SECRET = "test-secret-key-at-least-32-bytes-long";

    @Test
    void issuesAndVerifiesValidToken() {
        HmacJwtService service = new HmacJwtService(
            new AuthProperties(SECRET, 3600, "awamoney_session", false, 1800, true),
            JsonMapper.builder().build()
        );

        UUID userId = UUID.randomUUID();
        String token = service.issueToken(userId, "alice@example.com");

        Optional<HmacJwtService.JwtClaims> claims = service.verifyToken(token);
        assertThat(claims).isPresent();
        assertThat(claims.get().userId()).isEqualTo(userId);
        assertThat(claims.get().email()).isEqualTo("alice@example.com");
    }

    @Test
    void rejectsTamperedOrExpiredTokens() {
        JsonMapper mapper = JsonMapper.builder().build();
        HmacJwtService validService = new HmacJwtService(
            new AuthProperties(SECRET, 3600, "awamoney_session", false, 1800, true),
            mapper
        );
        String token = validService.issueToken(UUID.randomUUID(), "alice@example.com");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThat(validService.verifyToken(tampered)).isEmpty();

        HmacJwtService expiredService = new HmacJwtService(
            new AuthProperties(SECRET, -10, "awamoney_session", false, 1800, true),
            mapper
        );
        String expiredToken = expiredService.issueToken(UUID.randomUUID(), "alice@example.com");
        assertThat(validService.verifyToken(expiredToken)).isEmpty();
    }

    @Test
    void rejectsShortSecretsAtStartup() {
        assertThatThrownBy(() -> new HmacJwtService(
            new AuthProperties("too-short", 3600, "awamoney_session", false, 1800, true),
            JsonMapper.builder().build()
        )).isInstanceOf(IllegalStateException.class);
    }
}
