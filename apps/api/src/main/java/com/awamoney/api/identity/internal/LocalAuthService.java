// Local BCrypt + JWT implementation of AuthProvider, CurrentUser, and UserLookup.
package com.awamoney.api.identity.internal;

import com.awamoney.api.identity.AuthProvider;
import com.awamoney.api.identity.AuthenticatedUser;
import com.awamoney.api.identity.CurrentUser;
import com.awamoney.api.identity.UserLookup;
import com.awamoney.api.identity.UserStatus;
import com.awamoney.api.identity.UserSummary;
import com.awamoney.api.shared.error.BadRequestException;
import com.awamoney.api.shared.error.ConflictException;
import com.awamoney.api.shared.error.UnauthorizedException;
import com.awamoney.api.shared.security.OpaqueTokens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class LocalAuthService implements AuthProvider, CurrentUser, UserLookup {

    private static final Logger log = LoggerFactory.getLogger(LocalAuthService.class);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final HmacJwtService jwtService;
    private final AuthProperties authProperties;

    LocalAuthService(
        UserRepository userRepository,
        PasswordResetTokenRepository resetTokenRepository,
        PasswordEncoder passwordEncoder,
        HmacJwtService jwtService,
        AuthProperties authProperties
    ) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authProperties = authProperties;
    }

    @Override
    @Transactional
    public AuthSession register(RegisterCommand command) {
        String normalizedEmail = normalizeEmail(command.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists.");
        }

        UserEntity saved = userRepository.save(new UserEntity(
            UUID.randomUUID(),
            normalizedEmail,
            command.fullName().trim(),
            passwordEncoder.encode(command.password()),
            UserStatus.ACTIVE
        ));

        return createSession(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthSession login(LoginCommand command) {
        String normalizedEmail = normalizeEmail(command.email());
        UserEntity user = userRepository.findByEmail(normalizedEmail)
            .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password."));

        if (!passwordEncoder.matches(command.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("ACCOUNT_SUSPENDED", "This account is suspended.");
        }

        return createSession(user);
    }

    @Override
    @Transactional
    public PasswordResetInitiation requestPasswordReset(String email) {
        String normalizedEmail = normalizeEmail(email);
        Optional<UserEntity> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isEmpty() || userOpt.get().getStatus() != UserStatus.ACTIVE) {
            return new PasswordResetInitiation(true, null);
        }

        UserEntity user = userOpt.get();
        String rawToken = OpaqueTokens.generateToken();
        String tokenHash = OpaqueTokens.sha256Hex(rawToken);
        Instant expiresAt = Instant.now().plusSeconds(authProperties.passwordResetTtlSeconds());

        resetTokenRepository.save(new PasswordResetTokenEntity(
            UUID.randomUUID(),
            user.getId(),
            tokenHash,
            expiresAt
        ));

        if (authProperties.exposeLocalRecoveryToken()) {
            log.info("Generated local password reset token for userId={}", user.getId());
            return new PasswordResetInitiation(true, rawToken);
        }

        return new PasswordResetInitiation(true, null);
    }

    @Override
    @Transactional
    public void confirmPasswordReset(String rawToken, String newPassword) {
        String tokenHash = OpaqueTokens.sha256Hex(rawToken.trim());
        PasswordResetTokenEntity resetToken = resetTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BadRequestException("INVALID_RESET_TOKEN", "Password reset token is invalid."));

        Instant now = Instant.now();
        if (resetToken.getUsedAt() != null) {
            throw new BadRequestException("RESET_TOKEN_ALREADY_USED", "Password reset token has already been used.");
        }
        if (resetToken.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("RESET_TOKEN_EXPIRED", "Password reset token has expired.");
        }

        UserEntity user = userRepository.findById(resetToken.getUserId())
            .orElseThrow(() -> new BadRequestException("INVALID_RESET_TOKEN", "Associated user does not exist."));

        user.updatePasswordHash(passwordEncoder.encode(newPassword));
        resetToken.markUsed(now);
    }

    @Override
    public Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    @Override
    public AuthenticatedUser requireAuthenticated() {
        return currentUser()
            .orElseThrow(() -> new UnauthorizedException("UNAUTHORIZED", "Authentication is required."));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findById(UUID userId) {
        return userRepository.findById(userId).map(LocalAuthService::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findByEmail(String email) {
        return userRepository.findByEmail(normalizeEmail(email)).map(LocalAuthService::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, UserSummary> findByIds(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findAllById(userIds).stream()
            .map(LocalAuthService::toSummary)
            .collect(Collectors.toMap(UserSummary::userId, Function.identity()));
    }

    private AuthSession createSession(UserEntity user) {
        AuthenticatedUser authenticatedUser = new AuthenticatedUser(
            user.getId(),
            user.getEmail(),
            user.getFullName(),
            user.getStatus()
        );
        String accessToken = jwtService.issueToken(user.getId(), user.getEmail());
        return new AuthSession(authenticatedUser, accessToken);
    }

    private static UserSummary toSummary(UserEntity entity) {
        return new UserSummary(entity.getId(), entity.getEmail(), entity.getFullName(), entity.getStatus());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
