// JCA HMAC-SHA256 JWT issuer and verifier with constant-time signature comparison.
package com.awamoney.api.identity.internal;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * Signs and verifies compact HS256 JWTs using standard JCA HMAC-SHA256.
 */
@Component
class HmacJwtService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String HEADER_B64 = Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secretBytes;
    private final long ttlSeconds;
    private final ObjectMapper objectMapper;

    HmacJwtService(AuthProperties properties, ObjectMapper objectMapper) {
        this.secretBytes = properties.tokenSecret().getBytes(StandardCharsets.UTF_8);
        if (this.secretBytes.length < 32) {
            throw new IllegalStateException("app.auth.token-secret must be at least 32 bytes.");
        }
        this.ttlSeconds = properties.tokenTtlSeconds();
        this.objectMapper = objectMapper;
    }

    String issueToken(UUID userId, String email) {
        long nowEpoch = Instant.now().getEpochSecond();
        JwtPayload payload = new JwtPayload(userId.toString(), email, nowEpoch, nowEpoch + ttlSeconds);
        String payloadB64 = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(objectMapper.writeValueAsBytes(payload));
        String signingInput = HEADER_B64 + "." + payloadB64;
        String signatureB64 = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(sign(signingInput));
        return signingInput + "." + signatureB64;
    }

    Optional<JwtClaims> verifyToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3 || !HEADER_B64.equals(parts[0])) {
            return Optional.empty();
        }

        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSig = sign(signingInput);
        byte[] providedSig;
        try {
            providedSig = Base64.getUrlDecoder().decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }

        if (!MessageDigest.isEqual(expectedSig, providedSig)) {
            return Optional.empty();
        }

        try {
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            JwtPayload payload = objectMapper.readValue(payloadBytes, JwtPayload.class);
            if (payload.exp() <= Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(new JwtClaims(UUID.fromString(payload.sub()), payload.email()));
        } catch (IllegalArgumentException | JacksonException ex) {
            return Optional.empty();
        }
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("Failed to compute HMAC signature", ex);
        }
    }

    private record JwtPayload(String sub, String email, long iat, long exp) {
    }

    record JwtClaims(UUID userId, String email) {
    }
}
