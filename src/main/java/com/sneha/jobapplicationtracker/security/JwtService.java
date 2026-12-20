package com.sneha.jobapplicationtracker.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import com.sneha.jobapplicationtracker.entity.User;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

// Creates and checks login tokens (JWT, signed with HS256).
// A token is never logged by this class.
@Service
public class JwtService {

    private static final String ISSUER = "jobtrack";
    private static final int MIN_SECRET_BYTES = 32;
    private static final int MIN_DISTINCT_BYTES = 16;

    private static final List<String> OBVIOUS_PLACEHOLDERS = List.of(
            "changeme", "change-me", "secret", "password", "example",
            "your-secret", "replace", "jwt_secret"
    );

    private final byte[] key;
    private final Duration lifetime;
    private final Clock clock;

    @Autowired
    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {

        this(secret, expirationMinutes, Clock.systemUTC());
    }

    // Used by tests to control the clock.
    JwtService(String secret, long expirationMinutes, Clock clock) {

        this.key = decodeAndCheckSecret(secret);

        if (expirationMinutes < 1 || expirationMinutes > 1440) {
            throw new IllegalStateException(
                    "app.jwt.expiration-minutes must be between 1 and 1440."
            );
        }

        this.lifetime = Duration.ofMinutes(expirationMinutes);
        this.clock = clock;
    }

    public String generateToken(User user) {

        Instant now = clock.instant();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(lifetime)))
                .jwtID(UUID.randomUUID().toString())
                .build();

        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader(JWSAlgorithm.HS256), claims
            );
            jwt.sign(new MACSigner(key));
            return jwt.serialize();
        } catch (JOSEException exception) {
            throw new IllegalStateException("Could not create the login token.");
        }
    }

    public long getExpirationSeconds() {
        return lifetime.toSeconds();
    }

    // Returns the user ID only if the signature, algorithm, issuer and
    // expiry are all valid. Any problem returns an empty result.
    public Optional<Long> validateAndGetUserId(String token) {

        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        try {
            SignedJWT jwt = SignedJWT.parse(token);

            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())) {
                return Optional.empty();
            }

            if (!jwt.verify(new MACVerifier(key))) {
                return Optional.empty();
            }

            JWTClaimsSet claims = jwt.getJWTClaimsSet();

            if (!ISSUER.equals(claims.getIssuer())
                    || claims.getExpirationTime() == null
                    || claims.getSubject() == null) {
                return Optional.empty();
            }

            if (!claims.getExpirationTime().toInstant().isAfter(clock.instant())) {
                return Optional.empty();
            }

            return Optional.of(Long.parseLong(claims.getSubject()));

        } catch (ParseException | JOSEException | NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static byte[] decodeAndCheckSecret(String secret) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET is not set. Generate one and set it as an "
                            + "environment variable."
            );
        }

        String lower = secret.toLowerCase(Locale.ROOT);

        if (OBVIOUS_PLACEHOLDERS.stream().anyMatch(lower::contains)) {
            throw new IllegalStateException(
                    "JWT_SECRET looks like a placeholder. Use a generated value."
            );
        }

        byte[] decoded;

        try {
            decoded = Base64.getDecoder().decode(secret.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "JWT_SECRET must be Base64 text. Generate it with "
                            + "RandomNumberGenerator (see the setup steps)."
            );
        }

        if (decoded.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must decode to at least " + MIN_SECRET_BYTES
                            + " bytes."
            );
        }

        long distinctBytes = java.util.stream.IntStream.range(0, decoded.length)
                .mapToObj(index -> decoded[index])
                .collect(Collectors.toSet())
                .size();

        if (distinctBytes < MIN_DISTINCT_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET does not look random. Use a generated value."
            );
        }

        return decoded;
    }
}
