package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.entity.RefreshToken;
import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.exception.AuthenticationFailedException;
import com.sneha.jobapplicationtracker.repository.RefreshTokenRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

// Creates, rotates and revokes refresh tokens.
//
// Every refresh token can be used ONCE. Using it gives you a new access token
// and a new refresh token, and the old one is revoked. If a revoked token is
// used again, someone may have copied it, so every session of that user is
// ended.
@Service
public class RefreshTokenService {

    private static final String INVALID =
            "Your session has ended. Please log in again.";

    // Two tabs can refresh at the same moment. A token used up a few seconds
    // ago is rejected, but it is not treated as theft.
    private static final Duration REUSE_GRACE = Duration.ofSeconds(10);

    private static final int MAX_TOKEN_LENGTH = 200;

    private static final SecureRandom RANDOM = new SecureRandom();

    public record Rotation(User user, String refreshToken) {
    }

    private final RefreshTokenRepository repository;
    private final Duration lifetime;
    private final Clock clock;

    @Autowired
    public RefreshTokenService(
            RefreshTokenRepository repository,
            @Value("${app.jwt.refresh-expiration-days:14}") long lifetimeDays) {
        this(repository, lifetimeDays, Clock.systemUTC());
    }

    // Used by tests to control the clock.
    RefreshTokenService(
            RefreshTokenRepository repository,
            long lifetimeDays,
            Clock clock) {
        if (lifetimeDays < 1 || lifetimeDays > 90) {
            throw new IllegalStateException(
                    "app.jwt.refresh-expiration-days must be between 1 and 90."
            );
        }

        this.repository = repository;
        this.lifetime = Duration.ofDays(lifetimeDays);
        this.clock = clock;
    }

    // Creates a refresh token for the user and returns the plain value. The
    // plain value is shown once; only its hash is stored.
    @Transactional
    public String issue(User user) {
        Instant now = clock.instant();

        repository.deleteExpiredBefore(now.minus(Duration.ofDays(1)));

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);

        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        repository.save(new RefreshToken(user, hash(raw), now, now.plus(lifetime)));

        return raw;
    }

    // Uses up a refresh token and issues its replacement. The no-rollback rule
    // matters: ending every session after a replay must be saved even though
    // the request itself fails.
    @Transactional(noRollbackFor = AuthenticationFailedException.class)
    public Rotation rotate(String raw) {
        Instant now = clock.instant();

        RefreshToken token = find(raw)
                .orElseThrow(() -> new AuthenticationFailedException(INVALID));

        if (token.isRevoked()) {
            boolean justRotated =
                    token.getRevokedAt().plus(REUSE_GRACE).isAfter(now);

            if (!justRotated) {
                repository.revokeAllForUser(token.getUser().getId(), now);
            }

            throw new AuthenticationFailedException(INVALID);
        }

        if (!token.getExpiresAt().isAfter(now)) {
            throw new AuthenticationFailedException(INVALID);
        }

        token.revoke(now);

        User user = token.getUser();

        return new Rotation(user, issue(user));
    }

    // Logging out. An unknown or already used token is simply ignored.
    @Transactional
    public void revoke(String raw) {
        Instant now = clock.instant();

        find(raw).ifPresent(token -> token.revoke(now));
    }

    private Optional<RefreshToken> find(String raw) {
        if (raw == null || raw.isBlank() || raw.length() > MAX_TOKEN_LENGTH) {
            return Optional.empty();
        }

        return repository.findByTokenHash(hash(raw.trim()));
    }

    static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(raw.getBytes(StandardCharsets.UTF_8))
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.");
        }
    }
}
